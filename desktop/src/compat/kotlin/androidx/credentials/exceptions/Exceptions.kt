package androidx.credentials.exceptions

open class GetCredentialException(val type: String, errorMessage: CharSequence? = null) : Exception(errorMessage?.toString()) {
    val errorMessage: CharSequence? get() = message
}
class GetCredentialCancellationException(errorMessage: CharSequence? = null) : GetCredentialException("cancel", errorMessage)
class NoCredentialException(errorMessage: CharSequence? = null) : GetCredentialException("no-credential", errorMessage)
