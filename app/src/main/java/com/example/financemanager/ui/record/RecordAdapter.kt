package com.example.financemanager.ui.record

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.financemanager.data.model.Record
import com.example.financemanager.databinding.ItemRecordBinding
import com.example.financemanager.utils.DateUtils

// 移除错误的扩展属性定义
// private val ItemRecordBinding.tvAmount: Any

// 使用ListAdapter实现高效刷新
class RecordAdapter : ListAdapter<Record, RecordAdapter.RecordViewHolder>(RecordDiffCallback()) {

    // 视图持有者（修正Binding的泛型）
    inner class RecordViewHolder(private val binding: ItemRecordBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(record: Record) {
            // 绑定数据到布局（确保控件ID与布局中一致）
            binding.tvCategory.text = record.category
            binding.tvAmount.text = "¥${record.amount}"
            binding.tvTime.text = DateUtils.formatDate(record.createTime)
            binding.tvRemark.text = record.remark ?: "无备注"

            // 区分收入/支出：
            // （若record.type是Int，改为if (record.type == 0) 支出 else 收入）
            if (record.type == 0) {
                binding.tvAmount.setTextColor(
                    itemView.resources.getColor(android.R.color.holo_red_light, itemView.context.theme)
                )
            } else {
                binding.tvAmount.setTextColor(
                    itemView.resources.getColor(android.R.color.holo_green_light, itemView.context.theme)
                )
            }
        }
    }

    // 布局回调（修正Binding的inflate方式）
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecordViewHolder {
        val binding = ItemRecordBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return RecordViewHolder(binding)
    }

    // 绑定数据
    override fun onBindViewHolder(holder: RecordViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    // 差异回调（高效更新列表）
    class RecordDiffCallback : DiffUtil.ItemCallback<Record>() {
        override fun areItemsTheSame(oldItem: Record, newItem: Record): Boolean {
            // 确保Record的id是Int类型
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: Record, newItem: Record): Boolean {
            return oldItem == newItem
        }
    }
}