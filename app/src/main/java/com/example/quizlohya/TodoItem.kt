package com.example.quizlohya

import com.google.firebase.firestore.DocumentId



data class Task(
    @DocumentId
    val id: String = "",
    val name: String? = "",
    val date: String? = "",
    val isDone: Boolean = false
){
    constructor() : this("", "", "", false)
}