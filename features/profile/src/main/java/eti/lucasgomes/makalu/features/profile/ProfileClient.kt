package eti.lucasgomes.makalu.features.profile

import android.content.ContentResolver
import android.net.Uri
import eti.lucasgomes.makalu.components.ext.readBytes
import eti.lucasgomes.makalu.features.profile.model.ProfileResponse
import eti.lucasgomes.makalu.shared.model.ImageUploadResponse
import eti.lucasgomes.makalu.shared.network.HttpClientManager
import eti.lucasgomes.makalu.shared.network.Resource
import eti.lucasgomes.makalu.shared.network.unexpectedErrorWithException
import io.ktor.client.request.forms.formData
import io.ktor.client.request.forms.submitFormWithBinaryData
import io.ktor.client.request.get
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import kotlin.coroutines.cancellation.CancellationException

class ProfileClient(
    private val httpClientManager: HttpClientManager,
    private val contentResolver: ContentResolver
) {

    suspend fun getSelfProfile(): Resource<ProfileResponse> = httpClientManager.withApiResource {
        get("profile")
    }

    suspend fun uploadImage(uri: Uri): Resource<ImageUploadResponse> {
        val imageBytes = try {
            contentResolver.readBytes(uri)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return Resource.Error(unexpectedErrorWithException(e))
        }
        return httpClientManager.withApiResource {
            submitFormWithBinaryData(
                url = "profile/upload-image",
                formData = formData {
                    append(
                        "file",
                        imageBytes,
                        Headers.build {
                            append(HttpHeaders.ContentType, "image/jpeg")
                            append(
                                HttpHeaders.ContentDisposition,
                                "filename=${uri.lastPathSegment}"
                            )
                        }
                    )
                }
            )
        }
    }
}
