package com.example.amparroproject.dashboard

import android.os.CountDownTimer
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.amparroproject.data.model.Wager
import com.example.amparroproject.databinding.ItemWagerBinding
import java.util.concurrent.TimeUnit

class WagerAdapter(
    private val onWagerExpired: (wagerId: Long, consequence: String) -> Unit,
    private val onMarkComplete: (wagerId: Long) -> Unit
) : ListAdapter<Wager, WagerAdapter.WagerViewHolder>(WagerDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WagerViewHolder {
        val binding = ItemWagerBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return WagerViewHolder(binding, onWagerExpired, onMarkComplete)
    }

    override fun onBindViewHolder(holder: WagerViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    override fun onViewRecycled(holder: WagerViewHolder) {
        super.onViewRecycled(holder)
        holder.cancelTimer()
    }

    class WagerViewHolder(
        private val binding: ItemWagerBinding,
        private val onWagerExpired: (wagerId: Long, consequence: String) -> Unit,
        private val onMarkComplete: (wagerId: Long) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        private var countDownTimer: CountDownTimer? = null
        private var currentWager: Wager? = null

        fun bind(wager: Wager) {
            currentWager = wager
            binding.tvTarget.text = wager.target
            binding.tvConsequence.text = wager.consequence
            binding.btnMarkComplete.setOnClickListener { onMarkComplete(wager.id) }
            startCountdown(wager)
        }

        private fun startCountdown(wager: Wager) {
            cancelTimer()
            val remainingMs = wager.remainingMs()
            if (remainingMs <= 0L) {
                binding.tvCountdown.text = "00:00"
                onWagerExpired(wager.id, wager.consequence)
                return
            }

            countDownTimer = object : CountDownTimer(remainingMs, 1000L) {
                override fun onTick(millisUntilFinished: Long) {
                    binding.tvCountdown.text = formatTime(millisUntilFinished)
                }

                override fun onFinish() {
                    binding.tvCountdown.text = "00:00"
                    currentWager?.let { onWagerExpired(it.id, it.consequence) }
                }
            }.start()
        }

        fun cancelTimer() {
            countDownTimer?.cancel()
            countDownTimer = null
        }

        private fun formatTime(ms: Long): String {
            val minutes = TimeUnit.MILLISECONDS.toMinutes(ms)
            val seconds = TimeUnit.MILLISECONDS.toSeconds(ms) % 60
            return String.format("%02d:%02d", minutes, seconds)
        }
    }

    private class WagerDiffCallback : DiffUtil.ItemCallback<Wager>() {
        override fun areItemsTheSame(oldItem: Wager, newItem: Wager): Boolean = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Wager, newItem: Wager): Boolean = oldItem == newItem
    }
}
