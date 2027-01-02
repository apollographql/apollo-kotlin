package test.network

import com.apollographql.apollo.ApolloClient
import com.apollographql.apollo.api.http.ByteStringHttpBody
import com.apollographql.apollo.api.http.HttpMethod
import com.apollographql.apollo.api.http.HttpRequest
import com.apollographql.apollo.api.http.HttpResponse
import com.apollographql.apollo.network.http.CurlLoggingInterceptor
import com.apollographql.apollo.network.http.HttpInterceptorChain
import com.apollographql.apollo.testing.internal.runTest
import com.apollographql.mockserver.MockServer
import com.apollographql.mockserver.enqueueString
import okio.Buffer
import okio.use
import test.FooQuery
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CurlLoggingInterceptorTest {
  private class RecordingChain : HttpInterceptorChain {
    lateinit var request: HttpRequest

    override suspend fun proceed(request: HttpRequest): HttpResponse {
      this.request = request
      return HttpResponse.Builder(statusCode = 200).build()
    }
  }

  private suspend fun curlOf(request: HttpRequest, chain: HttpInterceptorChain = RecordingChain()): String {
    val commands = mutableListOf<String>()
    CurlLoggingInterceptor { commands.add(it) }.intercept(request, chain)
    return commands.single()
  }

  private fun HttpRequest.bodyUtf8(): String? {
    val buffer = Buffer()
    body?.writeTo(buffer) ?: return null
    return buffer.readUtf8()
  }

  @Test
  fun postRequestIsLoggedWithItsHeadersAndBody() = runTest {
    val request = HttpRequest.Builder(HttpMethod.Post, "https://example.com/graphql")
        .addHeader("accept", "application/json")
        .addHeader("X-Custom", "value")
        .body(ByteStringHttpBody("application/json", """{"query":"{ hero { name } }"}"""))
        .build()

    assertEquals(
        """curl 'https://example.com/graphql' -H 'accept: application/json' -H 'X-Custom: value' -H 'Content-Type: application/json' --data-raw '{"query":"{ hero { name } }"}'""",
        curlOf(request)
    )
  }

  @Test
  fun requestIsSentUnchangedAfterItsBodyIsRead() = runTest {
    val request = HttpRequest.Builder(HttpMethod.Post, "https://example.com/graphql")
        .addHeader("X-Custom", "value")
        .body(ByteStringHttpBody("application/json", """{"query":"{ hero { name } }"}"""))
        .build()
    val chain = RecordingChain()

    curlOf(request, chain)

    assertEquals(HttpMethod.Post, chain.request.method)
    assertEquals("https://example.com/graphql", chain.request.url)
    assertEquals(request.headers, chain.request.headers)
    assertEquals("application/json", chain.request.body?.contentType)
    assertEquals("""{"query":"{ hero { name } }"}""", chain.request.bodyUtf8())
  }

  @Test
  fun getRequestHasNoMethodAndNoBody() = runTest {
    val request = HttpRequest.Builder(HttpMethod.Get, "https://example.com/graphql?operationName=HeroName&variables=%7B%7D")
        .addHeader("Apollo-Require-Preflight", "true")
        .build()

    assertEquals(
        "curl 'https://example.com/graphql?operationName=HeroName&variables=%7B%7D' -H 'Apollo-Require-Preflight: true'",
        curlOf(request)
    )
  }

  @Test
  fun queryMethodIsGivenWithX() = runTest {
    val request = HttpRequest.Builder(HttpMethod.Query, "https://example.com/graphql")
        .body(ByteStringHttpBody("application/json", "{}"))
        .build()

    assertEquals(
        "curl 'https://example.com/graphql' -X QUERY -H 'Content-Type: application/json' --data-raw '{}'",
        curlOf(request)
    )
  }

  @Test
  fun singleQuotesAreEscaped() = runTest {
    val request = HttpRequest.Builder(HttpMethod.Post, "https://example.com/graphql")
        .addHeader("X-Name", "O'Brien")
        .body(ByteStringHttpBody("application/json", """{"variables":{"name":"O'Brien"}}"""))
        .build()

    assertEquals(
        """curl 'https://example.com/graphql' -H 'X-Name: O'\''Brien' -H 'Content-Type: application/json' --data-raw '{"variables":{"name":"O'\''Brien"}}'""",
        curlOf(request)
    )
  }

  @Test
  fun contentTypeHeaderIsNotRepeated() = runTest {
    val request = HttpRequest.Builder(HttpMethod.Post, "https://example.com/graphql")
        .addHeader("content-type", "application/json; charset=utf-8")
        .body(ByteStringHttpBody("application/json", "{}"))
        .build()

    assertEquals(
        "curl 'https://example.com/graphql' -H 'content-type: application/json; charset=utf-8' --data-raw '{}'",
        curlOf(request)
    )
  }

  @Test
  fun commandHasTheUrlAndTheBodyTheServerReceives() = runTest {
    MockServer().use { mockServer ->
      val commands = mutableListOf<String>()
      ApolloClient.Builder()
          .serverUrl(mockServer.url())
          .addHttpInterceptor(CurlLoggingInterceptor { commands.add(it) })
          .build()
          .use { apolloClient ->
            mockServer.enqueueString(FooQuery.successResponse)
            val response = apolloClient.query(FooQuery()).execute()
            assertEquals(42, response.data?.foo)

            val command = commands.single()
            val body = mockServer.takeRequest().body.utf8()
            assertTrue(command.startsWith("curl '${mockServer.url()}' "), command)
            assertTrue(command.contains(" -H 'Content-Type: application/json' "), command)
            assertTrue(command.endsWith(" --data-raw '$body'"), command)
          }
    }
  }
}
