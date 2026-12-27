package com.example.auth

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.TimeoutCancellationException
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.Locale

data class AuthFailureInfo(
    val message: String,
    val isNetworkError: Boolean = false,
    val isTimeout: Boolean = false,
    val isRetryable: Boolean = false,
    val errorCode: String = "",
)

/**
 * Centralized bilingual (English / Urdu) authentication & network error formatter
 * used by Google Sign-In, portal login, session verification, and account claiming.
 */
object AuthErrorFormatter {
    const val AUTH_TIMEOUT_MS = 18_000L

    fun isUrduLocale(languageTag: String = Locale.getDefault().language): Boolean {
        return languageTag.lowercase().startsWith("ur")
    }

    fun format(
        error: Throwable,
        isUrdu: Boolean = isUrduLocale(),
    ): AuthFailureInfo {
        if (error is TimeoutCancellationException || error is SocketTimeoutException) {
            return AuthFailureInfo(
                message = if (isUrdu) {
                    "درخواست کا وقت ختم ہو گیا ہے۔ براہِ کرم اپنا انٹرنیٹ چیک کریں اور دوبارہ کوشش کریں۔"
                } else {
                    "Request timed out. Please check your internet connection and try again."
                },
                isNetworkError = true,
                isTimeout = true,
                isRetryable = true,
                errorCode = "TIMEOUT",
            )
        }

        if (isNetworkThrowable(error)) {
            return AuthFailureInfo(
                message = if (isUrdu) {
                    "انٹرنیٹ کنکشن دستیاب نہیں ہے۔ براہِ کرم نیٹ ورک چیک کریں اور دوبارہ کوشش کریں۔"
                } else {
                    "No internet connection. Please check your network and try again."
                },
                isNetworkError = true,
                isRetryable = true,
                errorCode = "NETWORK_ERROR",
            )
        }

        if (error is FirebaseAuthInvalidCredentialsException) {
            val code = error.errorCode
            val msg = when (code) {
                "ERROR_INVALID_EMAIL" -> if (isUrdu) {
                    "ای میل یا صارف نام غلط ہے۔ براہِ کرم درست معلومات درج کریں۔"
                } else {
                    "Invalid email or username format. Please check and try again."
                }
                "ERROR_WRONG_PASSWORD", "ERROR_INVALID_LOGIN_CREDENTIALS" -> if (isUrdu) {
                    "غلط پاس ورڈ یا لاگ ان معلومات۔ براہِ کرم دوبارہ چیک کریں۔"
                } else {
                    "Incorrect password or login credentials. Please try again."
                }
                else -> if (isUrdu) {
                    "لاگ ان کی تصدیق ناکام ہو گئی۔ براہِ کرم درست معلومات درج کریں۔"
                } else {
                    "Invalid login credentials. Please verify your details and try again."
                }
            }
            return AuthFailureInfo(message = msg, errorCode = code)
        }

        if (error is FirebaseAuthInvalidUserException) {
            val code = error.errorCode
            val msg = when (code) {
                "ERROR_USER_DISABLED" -> if (isUrdu) {
                    "یہ اکاؤنٹ ایڈمنسٹریٹر کی طرف سے معطل کر دیا گیا ہے۔"
                } else {
                    "This account has been disabled by the administrator."
                }
                else -> if (isUrdu) {
                    "اس ای میل یا صارف نام سے کوئی اکاؤنٹ نہیں ملا۔"
                } else {
                    "No account found with this email or username."
                }
            }
            return AuthFailureInfo(message = msg, errorCode = code)
        }

        if (error is FirebaseAuthException) {
            return when (error.errorCode) {
                "ERROR_NETWORK_REQUEST_FAILED" -> AuthFailureInfo(
                    message = if (isUrdu) {
                        "لاگ ان کے دوران نیٹ ورک کی خرابی۔ براہِ کرم انٹرنیٹ چیک کریں۔"
                    } else {
                        "Network error during sign-in. Check your internet connection and try again."
                    },
                    isNetworkError = true,
                    isRetryable = true,
                    errorCode = error.errorCode,
                )
                "ERROR_OPERATION_NOT_ALLOWED" -> AuthFailureInfo(
                    message = if (isUrdu) {
                        "گوگل سائن ان اس وقت بند ہے۔ براہِ کرم ایڈمنسٹریٹر سے رابطہ کریں۔"
                    } else {
                        "Google Sign-In is disabled in Firebase Console. Enable the Google provider under Authentication."
                    },
                    errorCode = error.errorCode,
                )
                "ERROR_USER_DISABLED" -> AuthFailureInfo(
                    message = if (isUrdu) {
                        "یہ اکاؤنٹ معطل کر دیا گیا ہے۔"
                    } else {
                        "This account has been disabled by the administrator."
                    },
                    errorCode = error.errorCode,
                )
                "ERROR_TOO_MANY_REQUESTS" -> AuthFailureInfo(
                    message = if (isUrdu) {
                        "بہت زیادہ کوششیں کی گئیں۔ براہِ کرم تھوڑی دیر بعد کوشش کریں۔"
                    } else {
                        "Too many attempts. Please wait a moment and try again."
                    },
                    isRetryable = true,
                    errorCode = error.errorCode,
                )
                "ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL" -> AuthFailureInfo(
                    message = if (isUrdu) {
                        "یہ ای میل کسی دوسرے لاگ ان طریقے سے رجسٹرڈ ہے۔"
                    } else {
                        "An account already exists with this email using another sign-in method."
                    },
                    errorCode = error.errorCode,
                )
                "ERROR_INVALID_CREDENTIAL", "ERROR_WRONG_PASSWORD" -> AuthFailureInfo(
                    message = if (isUrdu) {
                        "غلط لاگ ان معلومات۔ براہِ کرم دوبارہ چیک کریں۔"
                    } else {
                        "Invalid credentials. Please verify your login details and try again."
                    },
                    errorCode = error.errorCode,
                )
                "ERROR_INVALID_EMAIL", "ERROR_USER_NOT_FOUND" -> AuthFailureInfo(
                    message = if (isUrdu) {
                        "غلط ای میل یا صارف نام۔ براہِ کرم درست معلومات درج کریں۔"
                    } else {
                        "Invalid email or username. Please check your details and try again."
                    },
                    errorCode = error.errorCode,
                )
                else -> AuthFailureInfo(
                    message = error.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: if (isUrdu) "لاگ ان ناکام ہو گیا۔" else "Authentication failed (${error.errorCode}).",
                    errorCode = error.errorCode,
                )
            }
        }

        if (error is FirebaseFirestoreException && error.code == FirebaseFirestoreException.Code.UNAVAILABLE) {
            return AuthFailureInfo(
                message = if (isUrdu) {
                    "سرور سے رابطہ نہیں ہو سکا۔ براہِ کرم اپنا انٹرنیٹ چیک کریں۔"
                } else {
                    "Unable to reach the server. Check your internet connection and retry."
                },
                isNetworkError = true,
                isRetryable = true,
                errorCode = "FIRESTORE_UNAVAILABLE",
            )
        }

        return AuthFailureInfo(
            message = error.localizedMessage?.takeIf { it.isNotBlank() }
                ?: if (isUrdu) "لاگ ان میں خرابی آئی۔ دوبارہ کوشش کریں۔" else "Sign-in failed. Please try again.",
            isRetryable = true,
            errorCode = error.javaClass.simpleName,
        )
    }

    fun isNetworkThrowable(error: Throwable): Boolean {
        return generateSequence(error) { it.cause }.any { cause ->
            cause is FirebaseNetworkException ||
                cause is UnknownHostException ||
                cause is ConnectException ||
                cause is SocketTimeoutException ||
                (cause is IOException && cause.message?.contains("network", ignoreCase = true) == true) ||
                cause.message?.contains("Unable to resolve host", ignoreCase = true) == true ||
                cause.message?.contains("network error", ignoreCase = true) == true
        }
    }

    fun portalConnectingMessage(portalLabel: String, isUrdu: Boolean = isUrduLocale()): String {
        return if (isUrdu) {
            "$portalLabel تصدیق ہو رہی ہے..."
        } else {
            "Verifying $portalLabel access..."
        }
    }
}
