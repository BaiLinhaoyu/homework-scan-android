package cn.blbkr.homeworkscan

import android.os.Bundle
import android.text.format.Formatter
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import cn.blbkr.homeworkscan.databinding.ActivityExportsBinding
import cn.blbkr.homeworkscan.util.ShareHelper
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
/*
 * 学生扫码作业提交与成绩统计（Android 版）
 * Copyright (C) 2026 白林不可燃
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License.
 */
/** 导出历史页：查看之前导出的 Excel。
 * 点击 = 分享单个；长按进入多选模式，可全选 / 批量分享 / 批量删除。 */
class ExportHistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityExportsBinding
    private val files = mutableListOf<File>()

    /** 多选模式状态 */
    private var selecting = false
    private val selected = mutableSetOf<File>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityExportsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.recyclerFiles.layoutManager = LinearLayoutManager(this)
        binding.recyclerFiles.adapter = adapter

        binding.btnBack.setOnClickListener { finish() }
        binding.btnCancelSel.setOnClickListener { exitSelectMode() }
        binding.btnSelAll.setOnClickListener {
            selected.clear()
            selected.addAll(files)
            binding.recyclerFiles.adapter?.notifyDataSetChanged()
            updateSelBar()
        }
        binding.btnSelNone.setOnClickListener {
            selected.clear()
            binding.recyclerFiles.adapter?.notifyDataSetChanged()
            updateSelBar()
        }
        binding.btnShareSel.setOnClickListener {
            if (selected.isNotEmpty()) ShareHelper.shareFiles(this, selected.toList(), "分享选中的文件")
        }
        binding.btnDeleteSel.setOnClickListener { confirmDeleteSelected() }

        refreshList()
    }

    override fun onResume() {
        super.onResume()
        refreshList()
    }

    override fun onBackPressed() {
        if (selecting) exitSelectMode() else super.onBackPressed()
    }

    private fun refreshList() {
        files.clear()
        files.addAll(ShareHelper.listExports(this))
        // 清理已不存在的选中项
        selected.retainAll(files.toSet())
        binding.tvEmpty.visibility =
            if (files.isEmpty() && !selecting) View.VISIBLE else View.GONE
        binding.recyclerFiles.adapter?.notifyDataSetChanged()
        updateSelBar()
    }

    // ---------- 多选模式 ----------

    private fun enterSelectMode(first: File) {
        selecting = true
        selected.clear()
        selected.add(first)
        binding.recyclerFiles.adapter?.notifyDataSetChanged()
        updateSelBar()
    }

    private fun exitSelectMode() {
        selecting = false
        selected.clear()
        binding.recyclerFiles.adapter?.notifyDataSetChanged()
        updateSelBar()
    }

    private fun updateSelBar() {
        binding.layoutSelBar.visibility = if (selecting) View.VISIBLE else View.GONE
        binding.btnBack.visibility = if (selecting) View.GONE else View.VISIBLE
        if (selecting) {
            binding.tvSelInfo.text = "已选择 ${selected.size} / ${files.size} 项"
            val enabled = selected.isNotEmpty()
            binding.btnShareSel.isEnabled = enabled
            binding.btnDeleteSel.isEnabled = enabled
        }
    }

    // ---------- 批量删除 ----------

    private fun confirmDeleteSelected() {
        val targets = selected.toList()
        if (targets.isEmpty()) return
        AlertDialog.Builder(this)
            .setTitle("确认删除")
            .setMessage("确定要删除选中的 ${targets.size} 个文件吗？\n（仅删除导出的文件，名单和记录不受影响）")
            .setPositiveButton("删除") { _, _ ->
                var ok = 0
                for (f in targets) if (f.delete()) ok++
                Toast.makeText(this, "已删除 $ok 个文件", Toast.LENGTH_SHORT).show()
                refreshList()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    // ---------- 列表 ----------

    private val adapter = object : RecyclerView.Adapter<FileVH>() {
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FileVH {
            val v = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_export, parent, false)
            return FileVH(v)
        }

        override fun getItemCount() = files.size

        override fun onBindViewHolder(holder: FileVH, position: Int) {
            val f = files[position]
            holder.tvName.text = f.name
            val time = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())
                .format(Date(f.lastModified()))
            holder.tvInfo.text =
                "${Formatter.formatShortFileSize(this@ExportHistoryActivity, f.length())}  |  $time"

            // 多选模式：显示勾选框；普通模式：隐藏
            holder.check.visibility = if (selecting) View.VISIBLE else View.GONE
            holder.check.isChecked = f in selected
            holder.root.setBackgroundColor(
                if (selecting && f in selected) 0xFFE3F2FD.toInt()
                else 0xFFFFFFFF.toInt()
            )

            holder.itemView.setOnClickListener {
                if (selecting) {
                    if (f in selected) selected.remove(f) else selected.add(f)
                    binding.recyclerFiles.adapter?.notifyItemChanged(position)
                    updateSelBar()
                } else {
                    ShareHelper.shareFile(this@ExportHistoryActivity, f, "再次分享")
                }
            }
            holder.itemView.setOnLongClickListener {
                if (!selecting) enterSelectMode(f)
                else {
                    if (f in selected) selected.remove(f) else selected.add(f)
                    binding.recyclerFiles.adapter?.notifyItemChanged(position)
                    updateSelBar()
                }
                true
            }
        }
    }

    class FileVH(v: View) : RecyclerView.ViewHolder(v) {
        val root: View = v
        val check: CheckBox = v.findViewById(R.id.checkFile)
        val tvName: TextView = v.findViewById(R.id.tvFileName)
        val tvInfo: TextView = v.findViewById(R.id.tvFileInfo)
    }
}
