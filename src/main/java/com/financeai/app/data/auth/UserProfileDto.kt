package com.financeai.app.data.auth

import com.financeai.app.core.model.CurrencyCode
import com.financeai.app.domain.auth.UserProfile

data class UserProfileDto(
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val preferredCurrency: String = CurrencyCode.DEFAULT.code,
    val languageCode: String = "es",
    val createdAtEpochMillis: Long = 0L,
    val updatedAtEpochMillis: Long = 0L,
) {
    fun toDomain(): UserProfile = UserProfile(
        uid = uid,
        displayName = displayName,
        email = email,
        preferredCurrency = CurrencyCode.fromCode(preferredCurrency),
        createdAtEpochMillis = createdAtEpochMillis,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )

    companion object {
        fun fromDomain(profile: UserProfile): UserProfileDto = UserProfileDto(
            uid = profile.uid,
            displayName = profile.displayName,
            email = profile.email,
            preferredCurrency = profile.preferredCurrency.code,
            languageCode = "es",
            createdAtEpochMillis = profile.createdAtEpochMillis,
            updatedAtEpochMillis = profile.updatedAtEpochMillis,
        )
    }
}
