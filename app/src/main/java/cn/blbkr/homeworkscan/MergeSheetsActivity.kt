package cn.blbkr.homeworkscan

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import cn.blbkr.homeworkscan.data.DataManager
import cn.blbkr.homeworkscan.data.ExcelHelper
import cn.blbkr.homeworkscan.data.Student
import cn.blbkr.homeworkscan.databinding.ActivityMergeBinding
/*
 * 学生扫码作业提交与成绩统计（Android 版）
 * Copyright (C) 2026 白林不可燃
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License.
 */
/** 多名单合并页：勾选多个名单，按条形码/学号去重后合成一个新名单 */
class MergeSheetsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMergeBinding
    private val sheets = mutableListOf<String>()
    private val checked = mutableSetOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMergeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.recyclerSheets.layoutManager = LinearLayoutManager(this)
        binding.recyclerSheets.adapter = adapter

        binding.btnMerge.setOnClickListener { doMerge() }
        binding.btnBack.setOnClickListener { finish() }

        refreshList()
    }

    private fun refreshList() {
        sheets.clear()
        sheets.addAll(DataManager.listSheets(this))
        checked.retainAll(sheets.toSet())
        if (sheets.isEmpty()) {
            binding.tvEmpty.visibility = View.VISIBLE
            binding.btnMerge.isEnabled = false
        } else {
            binding.tvEmpty.visibility = View.GONE
        }
        binding.recyclerSheets.adapter?.notifyDataSetChanged()
        updateButton()
    }

    private fun updateButton() {
        binding.btnMerge.isEnabled = checked.size >= 2
        binding.btnMerge.text = if (checked.size >= 2) "合并选中的 ${checked.size} 个名单"
        else "合并（至少选择 2 个名单）"
    }

    private val adapter = object : RecyclerView.Adapter<RowVH>() {
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RowVH {
            val v = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_sheet_check, parent, false)
            return RowVH(v)
        }

        override fun getItemCount() = sheets.size

        override fun onBindViewHolder(holder: RowVH, position: Int) {
            val name = sheets[position]
            holder.tvName.text = name
            holder.tvCount.text = try {
                "${ExcelHelper.readStudents(DataManager.excelFile(this@MergeSheetsActivity, name)).size} 人"
            } catch (e: Exception) {
                "读取失败"
            }
            holder.check.isChecked = name in checked
            holder.itemView.setOnClickListener {
                if (name in checked) checked.remove(name) else checked.add(name)
                holder.check.isChecked = name in checked
                updateButton()
            }
        }
    }

    class RowVH(v: View) : RecyclerView.ViewHolder(v) {
        val check: CheckBox = v.findViewById(R.id.checkSheet)
        val tvName: TextView = v.findViewById(R.id.tvSheetName)
        val tvCount: TextView = v.findViewById(R.id.tvSheetCount)
    }

    private fun doMerge() {
        val input = EditText(this).apply {
            hint = "如：高二年级合并、3班+5班"
            setText(sheets.filter { it in checked }.joinToString("+"))
            setSelectAllOnFocus(true)
        }
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("合并为新的名单")
            .setView(input)
            .setPositiveButton("合并") { _, _ ->
                val newName = input.text.toString().trim()
                if (newName.isEmpty()) {
                    Toast.makeText(this, "请输入新名单名称", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                if (newName in DataManager.listSheets(this)) {
                    Toast.makeText(this, "名单 '$newName' 已存在，请换个名称", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                try {
                    val merged = mergeStudents(checked.toList())
                    if (merged.isEmpty()) {
                        Toast.makeText(this, "所选名单中没有可合并的学生", Toast.LENGTH_LONG).show()
                        return@setPositiveButton
                    }
                    ExcelHelper.writeSheet(
                        DataManager.excelFile(this, newName),
                        listOf("姓名", "学号[学校]", "条形码编号", "学号[班级]"),
                        merged.map { listOf(it.name, it.studentId, it.barcode, it.classId) }
                    )
                    Toast.makeText(
                        this,
                        "已生成名单 '$newName'（${merged.size} 人），原名单不受影响",
                        Toast.LENGTH_LONG
                    ).show()
                    finish()
                } catch (e: Exception) {
                    Toast.makeText(this, "合并失败：${e.message}", Toast.LENGTH_LONG).show()
                }
            }
            .setNegativeButton("取消", null)
            .show()
    }

    /** 依次合并选中的名单，按条形码（为空时按学号）去重，保留先出现的学生 */
    private fun mergeStudents(names: List<String>): List<Student> {
        val seen = mutableSetOf<String>()
        val result = mutableListOf<Student>()
        for (name in names) {
            val students = ExcelHelper.readStudents(DataManager.excelFile(this, name))
            for (s in students) {
                if (s.name.isEmpty()) continue
                val key = s.barcode.ifEmpty { s.studentId }.ifEmpty { s.name }
                if (key.isEmpty() || key in seen) continue
                seen.add(key)
                result.add(s)
            }
        }
        return result
    }
}
