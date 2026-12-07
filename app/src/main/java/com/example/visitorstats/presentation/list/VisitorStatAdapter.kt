package com.example.visitorstats.presentation.list

import android.animation.ValueAnimator
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.OvershootInterpolator
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.visitorstats.R
import com.example.visitorstats.databinding.ItemVisitorStatBinding
import com.example.visitorstats.domain.util.ValueFormatter

class VisitorStatAdapter(
    private val onDetailClick: (VisitorListItemUi, View) -> Unit,
    private val onSaveClick: (VisitorListItemUi) -> Unit
) : ListAdapter<VisitorListItemUi, VisitorStatAdapter.VisitorStatViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VisitorStatViewHolder {
        val binding = ItemVisitorStatBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return VisitorStatViewHolder(binding, onDetailClick, onSaveClick)
    }

    override fun onBindViewHolder(holder: VisitorStatViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    override fun onBindViewHolder(
        holder: VisitorStatViewHolder,
        position: Int,
        payloads: MutableList<Any>
    ) {
        if (payloads.contains(PAYLOAD_SAVED_STATE)) {
            holder.bindSavedState(getItem(position), animate = true)
        } else {
            super.onBindViewHolder(holder, position, payloads)
        }
    }

    class VisitorStatViewHolder(
        private val binding: ItemVisitorStatBinding,
        private val onDetailClick: (VisitorListItemUi, View) -> Unit,
        private val onSaveClick: (VisitorListItemUi) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        private var stripAnimator: ValueAnimator? = null
        private var currentItem: VisitorListItemUi? = null

        init {
            binding.btnDetail.setOnClickListener {
                currentItem?.let { item -> onDetailClick(item, binding.cardRoot) }
            }
            binding.cardRoot.setOnClickListener {
                currentItem?.let { item -> onDetailClick(item, binding.cardRoot) }
            }
            binding.btnSave.setOnClickListener {
                currentItem?.let { item -> onSaveClick(item) }
            }
        }

        fun bind(item: VisitorListItemUi) {
            currentItem = item
            val stat = item.stat
            binding.cardRoot.transitionName = "visitor_card_${stat.id}"
            binding.tvDate.text = ValueFormatter.formatText(stat.date)
            binding.tvLabel.text = ValueFormatter.formatText(stat.label)
            binding.tvVisits.text = ValueFormatter.formatNumber(stat.nbVisits)
            binding.progressTraffic.progress = ValueFormatter.calculateTrafficProgress(
                stat.nbVisits,
                item.maxVisits
            )
            bindSavedState(item, animate = false)
        }

        fun bindSavedState(item: VisitorListItemUi, animate: Boolean) {
            currentItem = item
            val context = binding.root.context

            if (item.isSaved) {
                binding.tvSavedStatus.setText(R.string.status_saved_short)
                binding.tvSavedStatus.setBackgroundResource(R.drawable.bg_pill_saved)
                binding.tvSavedStatus.setTextColor(
                    ContextCompat.getColor(context, R.color.saved_pill_text)
                )

                binding.btnSave.setText(R.string.action_saved)
                binding.btnSave.setIconResource(R.drawable.ic_bookmark_check)
                binding.btnSave.backgroundTintList = ColorStateList.valueOf(
                    ContextCompat.getColor(context, R.color.saved_pill_bg)
                )
                binding.btnSave.setTextColor(
                    ContextCompat.getColor(context, R.color.saved_pill_text)
                )
                binding.btnSave.iconTint = ColorStateList.valueOf(
                    ContextCompat.getColor(context, R.color.saved_pill_text)
                )
                binding.btnSave.strokeWidth = (1 * context.resources.displayMetrics.density).toInt()
                binding.btnSave.strokeColor = ColorStateList.valueOf(
                    ContextCompat.getColor(context, R.color.saved_pill_stroke)
                )
            } else {
                binding.tvSavedStatus.setText(R.string.status_unsaved_short)
                binding.tvSavedStatus.setBackgroundResource(R.drawable.bg_pill_unsaved)
                binding.tvSavedStatus.setTextColor(
                    ContextCompat.getColor(context, R.color.unsaved_pill_text)
                )

                binding.btnSave.setText(R.string.action_save)
                binding.btnSave.setIconResource(R.drawable.ic_bookmark_add)
                binding.btnSave.backgroundTintList = ColorStateList.valueOf(
                    ContextCompat.getColor(context, R.color.primary_teal)
                )
                binding.btnSave.setTextColor(
                    ContextCompat.getColor(context, R.color.on_primary_teal)
                )
                binding.btnSave.iconTint = ColorStateList.valueOf(
                    ContextCompat.getColor(context, R.color.on_primary_teal)
                )
                binding.btnSave.strokeWidth = 0
            }

            updateAccentStripColor(item.isSaved, animate)

            if (animate) {
                binding.tvSavedStatus.animate().cancel()
                binding.tvSavedStatus.scaleX = 0.86f
                binding.tvSavedStatus.scaleY = 0.86f
                binding.tvSavedStatus.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(240L)
                    .setInterpolator(OvershootInterpolator(1.6f))
                    .start()
            }
        }

        private fun updateAccentStripColor(isSaved: Boolean, animate: Boolean) {
            val context = binding.root.context
            val targetColor = ContextCompat.getColor(
                context,
                if (isSaved) R.color.strip_saved else R.color.strip_unsaved
            )
            val startColor = ContextCompat.getColor(
                context,
                if (isSaved) R.color.strip_unsaved else R.color.strip_saved
            )

            val stripDrawable = binding.viewAccentStrip.background.mutate() as? GradientDrawable
                ?: return

            stripAnimator?.cancel()
            if (animate) {
                stripAnimator = ValueAnimator.ofArgb(startColor, targetColor).apply {
                    duration = 280L
                    addUpdateListener { animator ->
                        stripDrawable.setColor(animator.animatedValue as Int)
                    }
                    start()
                }
            } else {
                stripDrawable.setColor(targetColor)
            }
        }
    }

    private object DiffCallback : DiffUtil.ItemCallback<VisitorListItemUi>() {
        override fun areItemsTheSame(
            oldItem: VisitorListItemUi,
            newItem: VisitorListItemUi
        ): Boolean = oldItem.stat.id == newItem.stat.id

        override fun areContentsTheSame(
            oldItem: VisitorListItemUi,
            newItem: VisitorListItemUi
        ): Boolean = oldItem == newItem

        override fun getChangePayload(
            oldItem: VisitorListItemUi,
            newItem: VisitorListItemUi
        ): Any? {
            return if (oldItem.stat == newItem.stat &&
                oldItem.maxVisits == newItem.maxVisits &&
                oldItem.isSaved != newItem.isSaved
            ) {
                PAYLOAD_SAVED_STATE
            } else {
                null
            }
        }
    }

    companion object {
        private const val PAYLOAD_SAVED_STATE = "payload_saved_state"
    }
}
