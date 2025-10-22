package com.kadme.whereoil.sdx.service;

import java.time.Duration;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.reactive.function.client.WebClient;

import com.kadme.whereoil.sdx.config.OAuthProperties;
import com.kadme.whereoil.sdx.model.OAuthTokenResponse;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

/**
 * Token service
 * 
 * @author MarkoPortatil
 * @version 1.0.0
 * @since 13/08/2025
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TokenService {

	private final WebClient oauthWebClient;
	private final OAuthProperties props;

	/**
	 * Metodo que realiza la autenticacion para traer el token
	 * 
	 * @return {@link String}
	 */
	public Mono<String> getAccessToken() {
		MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
		form.add("grant_type", props.grantType());
		form.add("username", props.username());
		form.add("password", props.password());
		form.add("client_id", props.clientId());
		form.add("client_secret", props.clientSecret());
		form.add("scope", props.scope());

		return oauthWebClient.post().contentType(MediaType.APPLICATION_FORM_URLENCODED).bodyValue(form).retrieve()
				.bodyToMono(OAuthTokenResponse.class).map(OAuthTokenResponse::accessToken)
				.doOnNext(t -> log.debug("Token obtenido correctamente"))
				.retryWhen(Retry.backoff(2, Duration.ofMillis(300)))
				.doOnError(e -> log.error("Error obteniendo token", e));
	}
}
