package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class WalletExpense(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val amount: Double = 0.0,
    val category: String = "Food & Dining",
    val note: String = "",
    val expenseDate: String = "",
    val expenseTimeMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    companion object {
        val DEFAULT_CATEGORIES = listOf(
            "Food & Dining",
            "Groceries",
            "Transport",
            "Bills & Utilities",
            "Shopping",
            "Home & Rent",
            "Health",
            "Entertainment",
            "Other"
        )
    }
}

@Keep
@IgnoreExtraProperties
data class WalletConfig(
    @DocumentId val id: String = "main",
    val userId: String = "",
    val totalBalance: Double = 0.0,
    val currencySymbol: String = "₹",
    val customCategories: List<String> = emptyList(),
    val hiddenDefaultCategories: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    companion object {
        val CURRENCY_OPTIONS = listOf("₹", "$", "€", "£")
    }
}
