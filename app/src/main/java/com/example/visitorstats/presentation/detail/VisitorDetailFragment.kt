package com.example.visitorstats.presentation.detail

import android.animation.ObjectAnimator
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.visitorstats.R
import com.example.visitorstats.databinding.FragmentVisitorDetailBinding
import com.example.visitorstats.domain.util.ValueFormatter
import com.example.visitorstats.presentation.list.VisitorListItemUi
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.transition.MaterialArcMotion
import com.google.android.material.transition.MaterialContainerTransform
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class VisitorDetailFragment : Fragment() {

    private var _binding: FragmentVisitorDetailBinding? = null
    private val binding get() = _binding!!

    private val viewModel: VisitorDetailViewModel by viewModels()

    private var previousSavedState: Boolean? = null
    private var hasAnimatedEntrance = false
    private var progressAnimator: ObjectAnimator? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val containerColor = ContextCompat.getColor(requireContext(), R.color.canvas_bg)
        sharedElementEnterTransition = MaterialContainerTransform().apply {
            drawingViewId = R.id.nav_host_fragment
            duration = 380L
            scrimColor = Color.TRANSPARENT
            setAllContainerColors(containerColor)
            setPathMotion(MaterialArcMotion())
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentVisitorDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val statId = arguments?.getInt(VisitorDetailViewModel.ARG_STAT_ID, -1) ?: -1
        binding.detailRoot.transitionName = "visitor_card_$statId"

        applyWindowInsets()
        setupListeners()
        observeViewModel()
    }

    private fun applyWindowInsets() {
        val heroTopBase = binding.detailHeroHeader.paddingTop
        val bottomBarBase = binding.bottomActionBar.paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            binding.detailHeroHeader.updatePadding(top = heroTopBase + systemBars.top)
            binding.bottomActionBar.updatePadding(bottom = bottomBarBase + systemBars.bottom)
            insets
        }
    }

    private fun setupListeners() {
        binding.btnBack.setOnClickListener {
            findNavController().navigateUp()
        }
        binding.btnDetailSave.setOnClickListener { button ->
            button.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
            viewModel.onSaveClicked()
        }
    }

    private fun observeViewModel() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.uiState.collect { state ->
                        renderState(state)
                    }
                }
                launch {
                    viewModel.messages.collect { message ->
                        Snackbar.make(binding.root, message, Snackbar.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    private fun renderState(state: VisitorDetailUiState) {
        val stat = state.stat

        val formattedId = ValueFormatter.formatId(stat.rawId)
        val formattedDate = ValueFormatter.formatText(stat.date)
        val formattedLabel = ValueFormatter.formatText(stat.label)
        val formattedVisits = ValueFormatter.formatNumber(stat.nbVisits)

        binding.tvDetailIdChip.text = formattedId
        binding.tvDetailDateChip.text = formattedDate
        binding.tvDetailLabel.text = formattedLabel
        binding.tvDetailHeroVisits.text = formattedVisits

        binding.tvMetricVisits.text = formattedVisits
        binding.tvMetricUniqueVisitors.text = ValueFormatter.formatNumber(stat.nbUniqVisitors)
        binding.tvMetricActions.text = ValueFormatter.formatNumber(stat.nbActions)
        binding.tvMetricAvgTime.text = ValueFormatter.formatDuration(stat.avgTimeOnPage)

        binding.tvDetailFieldId.text = formattedId
        binding.tvDetailFieldDate.text = formattedDate
        binding.tvDetailFieldLabel.text = formattedLabel
        binding.tvDetailFieldDescription.text = ValueFormatter.formatText(stat.description)

        val targetProgress = ValueFormatter.calculateTrafficProgress(stat.nbVisits, state.maxVisits)
        if (!hasAnimatedEntrance) {
            hasAnimatedEntrance = true
            animateTrafficProgress(targetProgress)
            animateBentoTilesEntrance()
        } else {
            binding.progressDetailTraffic.progress = targetProgress
        }

        renderSavedState(state.isSaved)
    }

    private fun renderSavedState(isSaved: Boolean) {
        val context = requireContext()
        val animateBadge = previousSavedState != null && previousSavedState != isSaved
        previousSavedState = isSaved

        if (isSaved) {
            binding.tvDetailSavedBadge.setText(R.string.status_saved_short)
            binding.tvDetailSavedBadge.setBackgroundResource(R.drawable.bg_pill_saved)
            binding.tvDetailSavedBadge.setTextColor(
                ContextCompat.getColor(context, R.color.saved_pill_text)
            )

            binding.tvDetailFieldLocalStatus.setText(R.string.status_saved_full)
            binding.tvDetailFieldLocalStatus.setTextColor(
                ContextCompat.getColor(context, R.color.saved_pill_text)
            )
            binding.ivDetailDbIcon.imageTintList = ColorStateList.valueOf(
                ContextCompat.getColor(context, R.color.saved_pill_text)
            )

            binding.btnDetailSave.setText(R.string.action_already_saved_local)
            binding.btnDetailSave.setIconResource(R.drawable.ic_bookmark_check)
            binding.btnDetailSave.backgroundTintList = ColorStateList.valueOf(
                ContextCompat.getColor(context, R.color.saved_pill_bg)
            )
            binding.btnDetailSave.setTextColor(
                ContextCompat.getColor(context, R.color.saved_pill_text)
            )
            binding.btnDetailSave.iconTint = ColorStateList.valueOf(
                ContextCompat.getColor(context, R.color.saved_pill_text)
            )
            binding.btnDetailSave.strokeWidth = (1 * resources.displayMetrics.density).toInt()
            binding.btnDetailSave.strokeColor = ColorStateList.valueOf(
                ContextCompat.getColor(context, R.color.saved_pill_stroke)
            )
        } else {
            binding.tvDetailSavedBadge.setText(R.string.status_unsaved_short)
            binding.tvDetailSavedBadge.setBackgroundResource(R.drawable.bg_pill_unsaved)
            binding.tvDetailSavedBadge.setTextColor(
                ContextCompat.getColor(context, R.color.unsaved_pill_text)
            )

            binding.tvDetailFieldLocalStatus.setText(R.string.status_unsaved_full)
            binding.tvDetailFieldLocalStatus.setTextColor(
                ContextCompat.getColor(context, R.color.ink_primary)
            )
            binding.ivDetailDbIcon.imageTintList = ColorStateList.valueOf(
                ContextCompat.getColor(context, R.color.ink_secondary)
            )

            binding.btnDetailSave.setText(R.string.action_save_local)
            binding.btnDetailSave.setIconResource(R.drawable.ic_bookmark_add)
            binding.btnDetailSave.backgroundTintList = ColorStateList.valueOf(
                ContextCompat.getColor(context, R.color.primary_teal)
            )
            binding.btnDetailSave.setTextColor(
                ContextCompat.getColor(context, R.color.on_primary_teal)
            )
            binding.btnDetailSave.iconTint = ColorStateList.valueOf(
                ContextCompat.getColor(context, R.color.on_primary_teal)
            )
            binding.btnDetailSave.strokeWidth = 0
        }

        if (animateBadge) {
            binding.tvDetailSavedBadge.animate().cancel()
            binding.tvDetailSavedBadge.scaleX = 0.85f
            binding.tvDetailSavedBadge.scaleY = 0.85f
            binding.tvDetailSavedBadge.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(250L)
                .setInterpolator(OvershootInterpolator(1.6f))
                .start()
        }
    }

    private fun animateTrafficProgress(targetProgress: Int) {
        progressAnimator?.cancel()
        progressAnimator = ObjectAnimator.ofInt(
            binding.progressDetailTraffic,
            "progress",
            0,
            targetProgress
        ).apply {
            duration = 550L
            startDelay = 160L
            interpolator = DecelerateInterpolator()
            start()
        }
    }

    private fun animateBentoTilesEntrance() {
        val tiles = listOf(
            binding.tileVisits,
            binding.tileUniqueVisitors,
            binding.tileActions,
            binding.tileDuration,
            binding.cardFullInfo
        )
        tiles.forEachIndexed { index, card ->
            card.alpha = 0f
            card.translationY = 28f
            card.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(120L + (index * 45L))
                .setDuration(280L)
                .setInterpolator(DecelerateInterpolator())
                .start()
        }
    }

    override fun onDestroyView() {
        progressAnimator?.cancel()
        progressAnimator = null
        previousSavedState = null
        hasAnimatedEntrance = false
        _binding = null
        super.onDestroyView()
    }

    companion object {
        fun createArgs(item: VisitorListItemUi): Bundle {
            val stat = item.stat
            return Bundle().apply {
                putInt(VisitorDetailViewModel.ARG_STAT_ID, stat.id)
                stat.rawId?.let { putInt(VisitorDetailViewModel.ARG_RAW_ID, it) }
                stat.date?.let { putString(VisitorDetailViewModel.ARG_DATE, it) }
                stat.label?.let { putString(VisitorDetailViewModel.ARG_LABEL, it) }
                stat.nbVisits?.let { putInt(VisitorDetailViewModel.ARG_NB_VISITS, it) }
                stat.nbUniqVisitors?.let { putInt(VisitorDetailViewModel.ARG_NB_UNIQ_VISITORS, it) }
                stat.nbActions?.let { putInt(VisitorDetailViewModel.ARG_NB_ACTIONS, it) }
                stat.avgTimeOnPage?.let { putInt(VisitorDetailViewModel.ARG_AVG_TIME_ON_PAGE, it) }
                stat.description?.let { putString(VisitorDetailViewModel.ARG_DESCRIPTION, it) }
                putInt(VisitorDetailViewModel.ARG_MAX_VISITS, item.maxVisits)
                putBoolean(VisitorDetailViewModel.ARG_INITIAL_SAVED, item.isSaved)
            }
        }
    }
}
