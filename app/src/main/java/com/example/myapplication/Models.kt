package com.example.myapplication

import java.time.LocalDate
import java.util.UUID

enum class BookStatus {
    AVAILABLE,
    BORROWED,
    OVERDUE
}

enum class UserRole {
    LEADER,
    STUDENT
}

fun getEffectiveStatus(book: Book, today: LocalDate = LocalDate.now()): BookStatus {
    if (book.status == BookStatus.BORROWED && book.dueDate != null) {
        val due = try {
            LocalDate.parse(book.dueDate)
        } catch (_: Exception) {
            null
        }
        if (due != null && due.isBefore(today)) return BookStatus.OVERDUE
    }
    return book.status
}

data class Book(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val author: String = "",
    val barcode: String = "",
    val status: BookStatus = BookStatus.AVAILABLE,
    val dueDate: String? = null,
    val studentName: String? = null,
    val studentClass: String? = null,
    val studentId: String? = null,
    val coverUri: String? = null
)

data class Member(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val studentId: String? = null
)

data class LibraryGroup(
    val code: String = "",
    val name: String = "",
    val ownerId: String = "",
    val members: List<Member> = emptyList(),
    val pendingMembers: List<Member> = emptyList()
)

data class UserProfile(
    val inchargeName: String = "",
    val mobileNumber: String = "",
    val institutionName: String = "",
    val studentName: String = "",
    val studentClass: String = "",
    val studentId: String = ""
)
