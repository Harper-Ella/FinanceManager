package com.example.financemanager.ui.record

import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.financemanager.databinding.ActivityRecordListBinding
import com.example.financemanager.databinding.ItemRecordBinding
import com.example.financemanager.data.model.Record
import com.example.financemanager.viewmodel.RecordViewModel
import com.example.financemanager.utils.DateUtils
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import android.view.View
import androidx.lifecycle.Observer

class RecordAdapter : ListAdapter<Record, RecordAdapter.RecordViewHolder>(RecordDiffCallback()) {

    inner class RecordViewHolder(private val binding: ItemRecordBinding) :
        androidx.recyclerview.widget.RecyclerView.ViewHolder(binding.root) {

        fun bind(record: Record) {
            binding.tvCategory.text = record.category
            val amountText = if (record.type == 0) {
                "支出：¥${String.format("%.2f", record.amount)}"
            } else {
                "收入：¥${String.format("%.2f", record.amount)}"
            }
            binding.tvAmount.text = amountText
            binding.tvTime.text = DateUtils.formatDate(record.recordTime, DateUtils.DATE_FORMAT)
            binding.tvRemark.text = if (record.remark.isNotEmpty()) record.remark else "无备注"
        }
    }

    override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): RecordViewHolder {
        val binding = ItemRecordBinding.inflate(
            android.view.LayoutInflater.from(parent.context),
            parent,
            false
        )
        return RecordViewHolder(binding)
    }

    override fun onBindViewHolder(holder: RecordViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class RecordDiffCallback : DiffUtil.ItemCallback<Record>() {
        override fun areItemsTheSame(oldItem: Record, newItem: Record): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: Record, newItem: Record): Boolean {
            return oldItem == newItem
        }
    }
}

class RecordListActivity : AppCompatActivity() {
    private lateinit var binding: ActivityRecordListBinding
    private lateinit var recordViewModel: RecordViewModel
    private lateinit var recordAdapter: RecordAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRecordListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        recordViewModel = ViewModelProvider(this)[RecordViewModel::class.java]
        initRecyclerView()
        observeRecords()
    }

    private fun initRecyclerView() {
        recordAdapter = RecordAdapter()
        binding.rvRecords.apply {
            adapter = recordAdapter
            layoutManager = LinearLayoutManager(this@RecordListActivity)
            setHasFixedSize(true)
        }
    }

    private fun observeRecords() {
        // 使用显式的Observer避免生命周期问题
        recordViewModel.getAllRecords().observe(this, Observer { records ->
            recordAdapter.submitList(records)
            binding.tvEmpty.visibility = if (records.isNullOrEmpty()) {
                View.VISIBLE
            } else {
                View.GONE
            }
        })
    }
}