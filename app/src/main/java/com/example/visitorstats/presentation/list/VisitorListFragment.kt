package com.example.visitorstats.presentation.list

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.doOnPreDraw
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.FragmentNavigatorExtras
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.transition.TransitionManager
import com.example.visitorstats.R
import com.example.visitorstats.databinding.FragmentVisitorListBinding
import com.example.visitorstats.domain.util.ValueFormatter
import com.example.visitorstats.presentation.detail.VisitorDetailFragment
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.transition.MaterialElevationScale
import com.google.android.material.transition.MaterialFadeThrough
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class VisitorListFragment : Fragment() {

    private var _binding: FragmentVisitorListBinding? = null
    private val binding get() = _binding!!

    private val viewModel: VisitorListViewModel by viewModels()

    private lateinit var adapter: VisitorStatAdapter

    private var skeletonPulseAnimator: ObjectAnimator? = null
    private var totalVisitsAnimator: ValueAnimator? = null
    private var displayedTotalVisits: Int = -1
    private var displayedSavedCount: Int = -1
    private var currentRenderedStateKey: String? = null
    private var shouldRunLayoutAnimation: Boolean = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        exitTransition = MaterialElevationScale(false).apply {
            duration = 300L
        }
        reenterTransition = MaterialElevationScale(true).apply {
            duration = 300L
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentVisitorListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        postponeEnterTransition()

        applyWindowInsets()
        setupRecyclerView()
        setupListeners()
        observeViewModel()
    }

    private fun applyWindowInsets() {
        val heroTopBase = binding.heroContainer.paddingTop
        val listBottomBase = binding.rvVisitorStats.paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            binding.heroContainer.updatePadding(top = heroTopBase + systemBars.top)
            binding.rvVisitorStats.updatePadding(bottom = listBottomBase + systemBars.bottom)
            insets
        }
    }

    private fun setupRecyclerView() {
        adapter = VisitorStatAdapter(
            onDetailClick = { item, cardView ->
                navigateToDetail(item, cardView)
            },
            onSaveClick = { item ->
                binding.root.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                viewModel.onSaveClicked(item.stat)
            }
        )
        binding.rvVisitorStats.layoutManager = LinearLayoutManager(requireContext())
        binding.rvVisitorStats.adapter = adapter
        binding.rvVisitorStats.setHasFixedSize(false)
    }

    private fun setupListeners() {
        binding.swipeRefresh.setColorSchemeResources(R.color.primary_teal, R.color.hero_accent)
        binding.swipeRefresh.setOnRefreshListener {
            viewModel.refreshWithoutClearing()
        }

        binding.btnReload.setOnClickListener { button ->
            button.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
            spinReloadButton()
            viewModel.onReloadClicked()
        }

        binding.layoutError.btnRetry.setOnClickListener {
            viewModel.loadStats()
        }

        binding.layoutEmpty.btnEmptyReload.setOnClickListener {
            viewModel.onReloadClicked()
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
                    viewModel.isRefreshing.collect { refreshing ->
                        binding.swipeRefresh.isRefreshing = refreshing
                    }
                }
                launch {
                    viewModel.events.collect { event ->
                        handleEvent(event)
                    }
                }
            }
        }
    }

    private fun renderState(state: VisitorListUiState) {
        val nextKey = when (state) {
            VisitorListUiState.Loading -> "loading"
            VisitorListUiState.Empty -> "empty"
            is VisitorListUiState.Error -> "error"
            is VisitorListUiState.Success -> "success"
        }

        if (currentRenderedStateKey != null && currentRenderedStateKey != nextKey) {
            val fadeThrough = MaterialFadeThrough().apply { duration = 220L }
            TransitionManager.beginDelayedTransition(binding.stateContainer, fadeThrough)
        }
        currentRenderedStateKey = nextKey

        when (state) {
            VisitorListUiState.Loading -> {
                binding.rvVisitorStats.isVisible = false
                binding.layoutEmpty.root.isVisible = false
                binding.layoutError.root.isVisible = false
                binding.layoutLoading.root.isVisible = true
                startSkeletonPulse()
                binding.tvTotalVisits.text = ValueFormatter.EMPTY_PLACEHOLDER
                binding.tvSavedSummary.text = ValueFormatter.EMPTY_PLACEHOLDER
                startPostponedEnterTransition()
            }

            VisitorListUiState.Empty -> {
                stopSkeletonPulse()
                binding.layoutLoading.root.isVisible = false
                binding.rvVisitorStats.isVisible = false
                binding.layoutError.root.isVisible = false
                binding.layoutEmpty.root.isVisible = true
                binding.tvTotalVisits.text = "0"
                binding.tvSavedSummary.text = getString(R.string.hero_saved_format, 0, 0)
                startPostponedEnterTransition()
            }

            is VisitorListUiState.Error -> {
                stopSkeletonPulse()
                binding.layoutLoading.root.isVisible = false
                binding.rvVisitorStats.isVisible = false
                binding.layoutEmpty.root.isVisible = false
                binding.layoutError.root.isVisible = true
                binding.layoutError.tvErrorMessage.text = state.message
                binding.tvTotalVisits.text = ValueFormatter.EMPTY_PLACEHOLDER
                binding.tvSavedSummary.text = ValueFormatter.EMPTY_PLACEHOLDER
                startPostponedEnterTransition()
            }

            is VisitorListUiState.Success -> {
                stopSkeletonPulse()
                binding.layoutLoading.root.isVisible = false
                binding.layoutEmpty.root.isVisible = false
                binding.layoutError.root.isVisible = false
                binding.rvVisitorStats.isVisible = true

                animateTotalVisits(state.totalVisits)
                updateSavedSummary(state.savedCount, state.totalCount)

                adapter.submitList(state.items) {
                    val b = _binding ?: return@submitList
                    if (shouldRunLayoutAnimation) {
                        shouldRunLayoutAnimation = false
                        b.rvVisitorStats.scheduleLayoutAnimation()
                    }
                    b.rvVisitorStats.doOnPreDraw {
                        startPostponedEnterTransition()
                    }
                }
            }
        }
    }

    private fun handleEvent(event: VisitorListEvent) {
        when (event) {
            is VisitorListEvent.ShowMessage -> {
                Snackbar.make(binding.root, event.message, Snackbar.LENGTH_SHORT).show()
            }

            VisitorListEvent.TriggerListEntranceAnimation -> {
                shouldRunLayoutAnimation = true
            }
        }
    }

    private fun navigateToDetail(item: VisitorListItemUi, cardView: View) {
        val extras = FragmentNavigatorExtras(cardView to cardView.transitionName)
        findNavController().navigate(
            R.id.action_list_to_detail,
            VisitorDetailFragment.createArgs(item),
            null,
            extras
        )
    }

    private fun spinReloadButton() {
        binding.btnReload.animate().cancel()
        binding.btnReload.animate()
            .scaleX(0.95f)
            .scaleY(0.95f)
            .setDuration(90L)
            .withEndAction {
                _binding?.btnReload?.animate()
                    ?.scaleX(1f)
                    ?.scaleY(1f)
                    ?.setDuration(160L)
                    ?.setInterpolator(OvershootInterpolator())
                    ?.start()
            }
            .start()
    }

    private fun animateTotalVisits(targetVisits: Int) {
        if (displayedTotalVisits == targetVisits) return
        val startValue = if (displayedTotalVisits < 0) 0 else displayedTotalVisits
        displayedTotalVisits = targetVisits

        totalVisitsAnimator?.cancel()
        totalVisitsAnimator = ValueAnimator.ofInt(startValue, targetVisits).apply {
            duration = 480L
            interpolator = DecelerateInterpolator()
            addUpdateListener { animator ->
                val b = _binding ?: return@addUpdateListener
                b.tvTotalVisits.text = ValueFormatter.formatNumber(animator.animatedValue as Int)
            }
            start()
        }
    }

    private fun updateSavedSummary(savedCount: Int, totalCount: Int) {
        binding.tvSavedSummary.text = getString(R.string.hero_saved_format, savedCount, totalCount)
        if (displayedSavedCount != -1 && displayedSavedCount != savedCount) {
            binding.tvSavedSummary.animate().cancel()
            binding.tvSavedSummary.scaleX = 0.9f
            binding.tvSavedSummary.scaleY = 0.9f
            binding.tvSavedSummary.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(220L)
                .setInterpolator(OvershootInterpolator(1.4f))
                .start()
        }
        displayedSavedCount = savedCount
    }

    private fun startSkeletonPulse() {
        if (skeletonPulseAnimator?.isRunning == true) return
        skeletonPulseAnimator = ObjectAnimator.ofFloat(
            binding.layoutLoading.skeletonContainer,
            View.ALPHA,
            1f,
            0.45f
        ).apply {
            duration = 650L
            repeatMode = ValueAnimator.REVERSE
            repeatCount = ValueAnimator.INFINITE
            start()
        }
    }

    private fun stopSkeletonPulse() {
        skeletonPulseAnimator?.cancel()
        skeletonPulseAnimator = null
        _binding?.layoutLoading?.skeletonContainer?.alpha = 1f
    }

    override fun onDestroyView() {
        stopSkeletonPulse()
        totalVisitsAnimator?.cancel()
        totalVisitsAnimator = null
        currentRenderedStateKey = null
        displayedTotalVisits = -1
        displayedSavedCount = -1
        _binding = null
        super.onDestroyView()
    }
}
