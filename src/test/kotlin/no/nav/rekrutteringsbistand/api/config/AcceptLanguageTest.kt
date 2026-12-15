package no.nav.rekrutteringsbistand.api.config

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.core.io.FileSystemResource
import org.springframework.http.HttpEntity
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.test.annotation.DirtiesContext
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource

// Egen kontekst pga. @DynamicPropertySource; lukkes etterpå så den ikke holder på databasetilkoblinger.
@DirtiesContext
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AcceptLanguageTest {

    companion object {
        /**
         * src/test/resources/application.yml skygger for src/main/resources/application.yml,
         * så vi henter verdien fra hovedkonfigurasjonen for å teste den som brukes i dev og prod.
         */
        @JvmStatic
        @DynamicPropertySource
        fun maxLocaleCountFraHovedkonfigurasjon(registry: DynamicPropertyRegistry) {
            val hovedkonfigurasjon = YamlPropertiesFactoryBean().apply {
                setResources(FileSystemResource("src/main/resources/application.yml"))
            }.`object`
            val maxLocaleCount = requireNotNull(hovedkonfigurasjon?.getProperty("server.tomcat.max-locale-count")) {
                "server.tomcat.max-locale-count mangler i src/main/resources/application.yml"
            }
            registry.add("server.tomcat.max-locale-count") { maxLocaleCount }
        }
    }

    @LocalServerPort
    private var port = 0

    private val restTemplate = TestRestTemplate()

    @Test
    fun `request med mer enn ti språk i Accept-Language skal ikke feile`() {
        val femtenSpråk = listOf(
            "nb", "nn", "no", "en-GB", "en-US", "en", "sv", "da", "de",
            "fr", "es", "it", "nl", "fi", "pl"
        ).joinToString(",")
        val headers = HttpHeaders().apply { set(HttpHeaders.ACCEPT_LANGUAGE, femtenSpråk) }

        val respons = restTemplate.exchange(
            "http://localhost:$port/actuator/health",
            HttpMethod.GET,
            HttpEntity<Void>(headers),
            String::class.java
        )

        assertThat(respons.statusCode).isEqualTo(HttpStatus.OK)
    }
}
