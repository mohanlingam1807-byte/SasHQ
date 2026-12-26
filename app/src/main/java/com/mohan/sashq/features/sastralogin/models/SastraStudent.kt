package com.mohan.sashq.features.sastralogin.models

data class SastraStudent(
    val name: String,
    val registerNumber: String,
    val degree: String,
    val semester: String,
    val cgpa: String,
    val profileImageUrl: String?
)