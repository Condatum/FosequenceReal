package com.example.amparroproject.sequence

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.amparroproject.R
import android.text.Editable
import android.text.TextWatcher

/**
 * RecyclerView Adapter for the distributed penalties list
 * in the Sequence Constructor. Shown only when DISTRIBUTED
 * penalty mode is selected.
 */
class PenaltyAdapter(
    private val penalties: MutableList<String>,
    private val onPenaltyDeleted: (Int) -> Unit
) : RecyclerView.Adapter<PenaltyAdapter.PenaltyViewHolder>() {

    inner class PenaltyViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val etPenalty: EditText = itemView.findViewById(R.id.etPenaltyDescription)
        val btnDelete: TextView = itemView.findViewById(R.id.btnDeletePenalty)

        private var watcher: TextWatcher? = null

        fun bind(position: Int) {
            watcher?.let { etPenalty.removeTextChangedListener(it) }
            etPenalty.setText(penalties[position])

            watcher = object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    val pos = adapterPosition
                    if (pos != RecyclerView.NO_POSITION) {
                        penalties[pos] = s?.toString() ?: ""
                    }
                }
            }
            etPenalty.addTextChangedListener(watcher)

            btnDelete.setOnClickListener {
                val pos = adapterPosition
                if (pos != RecyclerView.NO_POSITION) {
                    onPenaltyDeleted(pos)
                }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PenaltyViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_penalty, parent, false)
        return PenaltyViewHolder(view)
    }

    override fun onBindViewHolder(holder: PenaltyViewHolder, position: Int) {
        holder.bind(position)
    }

    override fun getItemCount(): Int = penalties.size
}
