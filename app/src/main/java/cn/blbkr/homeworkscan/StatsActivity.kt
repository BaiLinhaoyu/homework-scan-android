package cn.blbkr.homeworkscan

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import cn.blbkr.homeworkscan.data.DataManager
import cn.blbkr.homeworkscan.data.StatusConfig
import cn.blbkr.homeworkscan.databinding.ActivityStatsBinding
/*
 * 学生扫码作业提交与成绩统计（Android 版）
 * Copyright (C) 2026 白林不可燃
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License.
 */
/** 统计图表页：作业提交状态分布 + 成绩分数段分布（纯 Canvas 柱状图，无第三方依赖） */
class StatsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStatsBinding
    private lateinit var data: DataManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStatsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val sheetName = intent.getStringExtra("sheet") ?: run { finish(); return }
        data = DataManager(this, sheetName)
        data.loadData()

        binding.btnBack.setOnClickListener { finish() }

        showHomeworkChart()
        showScoreChart()
    }

    /** 作业状态分布图：各状态人数 */
    private fun showHomeworkChart() {
        val total = data.students.size
        val counts = mutableMapOf<Int, Int>()
        for (s in data.students) {
            val st = data.getHomeworkStatus(s.barcode).status
            counts[st] = (counts[st] ?: 0) + 1
        }
        val bars = StatusConfig.NAMES.toSortedMap().map { (status, name) ->
            BarChartView.Bar(
                label = name,
                value = (counts[status] ?: 0).toDouble(),
                color = StatusConfig.BG[status] ?: 0xFF90A4AE.toInt()
            )
        }
        binding.chartHomework.bars = bars

        val submitted = counts[1] ?: 0
        val percent = if (total > 0) submitted * 100 / total else 0
        binding.tvHomeworkStat.text =
            "总计：$total 人  |  已提交：$submitted 人（$percent%）  |  待提交：${counts[0] ?: 0} 人"
    }

    /** 成绩分数段分布图：60 以下 / 60-69 / 70-79 / 80-89 / 90-99 / 100 及以上 */
    private fun showScoreChart() {
        val buckets = listOf("<60", "60-69", "70-79", "80-89", "90-99", "≥100")
        val counts = IntArray(buckets.size)
        val scores = data.students.mapNotNull { data.getScore(it.barcode)?.score }

        for (sc in scores) {
            val idx = when {
                sc < 60 -> 0
                sc < 70 -> 1
                sc < 80 -> 2
                sc < 90 -> 3
                sc < 100 -> 4
                else -> 5
            }
            counts[idx]++
        }

        val colors = listOf(
            0xFFE57373.toInt(), 0xFFFFB74D.toInt(), 0xFFFFF176.toInt(),
            0xFF81C784.toInt(), 0xFF4CAF50.toInt(), 0xFF2E7D32.toInt()
        )
        binding.chartScores.bars = buckets.mapIndexed { i, label ->
            BarChartView.Bar(label, counts[i].toDouble(), colors[i])
        }

        if (scores.isEmpty()) {
            binding.tvScoreStat.text = "尚无成绩记录，扫码或点击学生录入成绩后自动更新"
            return
        }
        val avg = scores.average()
        val max = scores.max()
        val min = scores.min()
        val pass = scores.count { it >= 60 }
        binding.tvScoreStat.text =
            "已录入：${scores.size} 人  |  平均分：%.1f  |  最高：%s  |  最低：%s  |  及格：$pass 人（${pass * 100 / scores.size}%）"
                .format(avg, trimNum(max), trimNum(min))
    }

    private fun trimNum(v: Double): String =
        if (v == v.toLong().toDouble()) v.toLong().toString() else v.toString()
}
