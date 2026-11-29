package zone.thewired.droid.core.testing

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf

/**
 * An [HttpClient] that answers from [routes] instead of the network: each key
 * is a full URL, each value the JSON body served for it with status 200.
 * Every other URL answers 404. Tests never touch the real network.
 */
public fun mockHttpClient(routes: Map<String, String>): HttpClient =
    HttpClient(
        MockEngine { request ->
            val body = routes[request.url.toString()]
            if (body == null) {
                respond(content = "", status = HttpStatusCode.NotFound)
            } else {
                respond(
                    content = body,
                    status = HttpStatusCode.OK,
                    headers =
                        headersOf(
                            name = HttpHeaders.ContentType,
                            value = ContentType.Application.Json.toString(),
                        ),
                )
            }
        },
    )
