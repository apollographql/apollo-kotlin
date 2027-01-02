package com.apollographql.apollo.network.http

import com.apollographql.apollo.api.http.ByteStringHttpBody
import com.apollographql.apollo.api.http.HttpMethod
import com.apollographql.apollo.api.http.HttpRequest
import com.apollographql.apollo.api.http.HttpResponse
import okio.Buffer
import kotlin.jvm.JvmOverloads

/**
 * An interceptor that logs each request as a curl command, to replay it from a terminal or share it with other developers.
 *
 * Example:
 * ```
 * curl 'https://example.com/graphql' -H 'accept: application/json' -H 'Content-Type: application/json' --data-raw '{"operationName":"HeroName","variables":{},"query":"query HeroName { hero { name } }"}'
 * ```
 *
 * Caution: the command contains the headers and the body of the request, including any credentials such as an `Authorization` header.
 *
 * To log the body, it is loaded into memory: when uploading files, this may cause OutOfMemoryErrors. The body is logged as UTF-8 text, so a
 * binary body, such as a file upload, doesn't replay as is.
 *
 * @param log a callback that gets called with the curl command of each request.
 */
class CurlLoggingInterceptor @JvmOverloads constructor(
    private val log: (String) -> Unit = { println(it) },
) : HttpInterceptor {
  override suspend fun intercept(
      request: HttpRequest,
      chain: HttpInterceptorChain,
  ): HttpResponse {
    val requestBody = request.body
    if (requestBody == null) {
      log(request.toCurl(contentType = null, body = null))
      return chain.proceed(request)
    }

    val buffer = Buffer()
    requestBody.writeTo(buffer)
    val bodyByteString = buffer.readByteString()
    log(request.toCurl(contentType = requestBody.contentType, body = bodyByteString.utf8()))
    return chain.proceed(
        request.newBuilder()
            .body(ByteStringHttpBody(contentType = requestBody.contentType, bodyByteString))
            .build()
    )
  }

  private fun HttpRequest.toCurl(contentType: String?, body: String?): String {
    val arguments = mutableListOf("curl", url.shellQuoted())
    // curl sends a GET, or a POST when there is a body: other methods must be given with -X
    val inferredMethod = if (body == null) HttpMethod.Get else HttpMethod.Post
    if (method != inferredMethod) {
      arguments += listOf("-X", method.name.uppercase())
    }
    headers.forEach {
      arguments += listOf("-H", "${it.name}: ${it.value}".shellQuoted())
    }
    // The content type of the body isn't in the headers: HttpEngine sends it from the body
    if (contentType != null && headers.none { it.name.equals("Content-Type", ignoreCase = true) }) {
      arguments += listOf("-H", "Content-Type: $contentType".shellQuoted())
    }
    if (body != null) {
      arguments += listOf("--data-raw", body.shellQuoted())
    }
    return arguments.joinToString(" ")
  }

  /**
   * Quotes this string for a POSIX shell: nothing is special inside single quotes, except the single quote itself, which is written as `'\''`.
   */
  private fun String.shellQuoted(): String = "'" + replace("'", "'\\''") + "'"
}
