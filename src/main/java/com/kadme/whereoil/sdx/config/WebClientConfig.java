package com.kadme.whereoil.sdx.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;

import reactor.netty.http.client.HttpClient;

/**
 * WebClient para invocacion de servicios
 * 
 * @author MarkoPortatil
 * @version 1.0.0
 * @since 13/08/2025 
 */
@Configuration
@EnableConfigurationProperties({ SdxProperties.class, OAuthProperties.class })
public class WebClientConfig {

	/**
	 * Servicio de autenticacion
	 * @param oauth
	 * @return
	 */
	@Bean
	WebClient oauthWebClient(OAuthProperties oauth) {
		HttpClient http = HttpClient.create();

		return WebClient.builder().clientConnector(new ReactorClientHttpConnector(http)).baseUrl(oauth.tokenUrl())
				.build();
	}

	/**
	 * Consulta de url de archivo con visualizacion
	 * 
	 * @param sdx
	 * @return
	 */
	@Bean
	WebClient sdxWebClient(SdxProperties sdx) {
		HttpClient http = HttpClient.create().followRedirect(true).compress(false);

		return WebClient.builder().clientConnector(new ReactorClientHttpConnector(http)).baseUrl(sdx.baseUrl()).build();
	}
}
