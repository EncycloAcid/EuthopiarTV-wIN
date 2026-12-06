package com.google.android.libraries.identity.googleid

import android.os.Bundle
import androidx.credentials.CredentialOption

class GetGoogleIdOption private constructor(val serverClientId: String, val nonce: String?) : CredentialOption() {
    class Builder {
        private var clientId = ""
        private var nonce: String? = null
        fun setFilterByAuthorizedAccounts(b: Boolean) = this
        fun setServerClientId(id: String) = apply { clientId = id }
        fun setAutoSelectEnabled(b: Boolean) = this
        fun setNonce(n: String?) = apply { nonce = n }
        fun build() = GetGoogleIdOption(clientId, nonce)
    }
}

class GoogleIdTokenCredential private constructor(val idToken: String) {
    companion object {
        const val TYPE_GOOGLE_ID_TOKEN_CREDENTIAL = "com.google.android.libraries.identity.googleid.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL"
        const val BUNDLE_KEY_ID_TOKEN = "com.google.android.libraries.identity.googleid.BUNDLE_KEY_ID_TOKEN"
        @JvmStatic fun createFrom(data: Bundle) = GoogleIdTokenCredential(data.getString(BUNDLE_KEY_ID_TOKEN) ?: error("missing id token"))
    }
}
