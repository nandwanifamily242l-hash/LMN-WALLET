package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class LmnWallet(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val ownerName: String = "Me",
    val partnerId: String = "",
    val partnerName: String = "Wife",
    val title: String = "LMN Wallet",
    val shareCode: String = "",
    val currencySymbol: String = "₹",
    val linkEnabled: Boolean = true,
    val memberIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LmnWalletEntry(
    @DocumentId val id: String = "",
    val walletId: String = "",
    val ownerId: String = "",
    val createdByUid: String = "",
    val createdByName: String = "",
    val payerRole: String = ROLE_OWNER, // "OWNER" or "PARTNER"
    val amount: Double = 0.0,
    val note: String = "",
    val entryTimeMillis: Long = 0L,
    val allowLinkView: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    companion object {
        const val ROLE_OWNER = "OWNER"
        const val ROLE_PARTNER = "PARTNER"
    }
}
