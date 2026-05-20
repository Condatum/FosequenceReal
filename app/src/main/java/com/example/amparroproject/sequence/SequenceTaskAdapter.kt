package com.example.amparroproject.sequence

import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.amparroproject.R

/**
 * Data class representing a task being built in the Sequence Constructor.
 * Mutable because the user is actively editing these fields.
 */
data class ConstructorTask(
    var description: String = "",
    var timeValue: Int = 30,
    var timeUnitMinutes: Boolean = true // true = MINS, false = HOURS
) {
    /** Returns the actual time limit in minutes. */
    fun getTimeLimitMinutes(): Int {
        return if (timeUnitMinutes) timeValue else timeValue * 60
    }
}

/**
 * RecyclerView Adapter for the task list in the Sequence Constructor.
 *
 * Each item has a task description input, time value input,
 * unit spinner (MINS/HOURS), and delete button.
 */
class SequenceTaskAdapter(
    private val tasks: MutableList<ConstructorTask>,
    private val onTaskDeleted: (Int) -> Unit
) : RecyclerView.Adapter<SequenceTaskAdapter.TaskViewHolder>() {

    inner class TaskViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvTaskNumber: TextView = itemView.findViewById(R.id.tvTaskNumber)
        val etDescription: EditText = itemView.findViewById(R.id.etTaskDescription)
        val etTimeLimit: EditText = itemView.findViewById(R.id.etTimeLimit)
        val spinnerTimeUnit: Spinner = itemView.findViewById(R.id.spinnerTimeUnit)
        val btnDelete: TextView = itemView.findViewById(R.id.btnDeleteTask)

        private var descWatcher: TextWatcher? = null
        private var timeWatcher: TextWatcher? = null

        fun bind(task: ConstructorTask, position: Int) {
            tvTaskNumber.text = String.format("%02d", position + 1)

            // Remove old watchers before setting text
            descWatcher?.let { etDescription.removeTextChangedListener(it) }
            timeWatcher?.let { etTimeLimit.removeTextChangedListener(it) }

            etDescription.setText(task.description)
            etTimeLimit.setText(task.timeValue.toString())

            // Setup spinner
            val units = arrayOf("MINS", "HOURS")
            val adapter = ArrayAdapter(
                itemView.context,
                android.R.layout.simple_spinner_item,
                units
            ).apply {
                setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            }
            spinnerTimeUnit.adapter = adapter
            spinnerTimeUnit.setSelection(if (task.timeUnitMinutes) 0 else 1)

            spinnerTimeUnit.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                    task.timeUnitMinutes = pos == 0
                }
                override fun onNothingSelected(parent: AdapterView<*>?) {}
            }

            // Set up watchers
            descWatcher = object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    task.description = s?.toString() ?: ""
                }
            }
            etDescription.addTextChangedListener(descWatcher)

            timeWatcher = object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    task.timeValue = s?.toString()?.toIntOrNull() ?: 0
                }
            }
            etTimeLimit.addTextChangedListener(timeWatcher)

            btnDelete.setOnClickListener {
                val pos = adapterPosition
                if (pos != RecyclerView.NO_POSITION) {
                    onTaskDeleted(pos)
                }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_sequence_task, parent, false)
        return TaskViewHolder(view)
    }

    override fun onBindViewHolder(holder: TaskViewHolder, position: Int) {
        holder.bind(tasks[position], position)
    }

    override fun getItemCount(): Int = tasks.size
}
