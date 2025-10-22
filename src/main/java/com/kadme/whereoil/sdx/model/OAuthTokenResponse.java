package com.kadme.whereoil.sdx.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Respuesta de la autenticacion
 * 
 * @author MarkoPortatil
 * @version 1.0.0
 * @since 13/08/2025
 */
public record OAuthTokenResponse(@JsonProperty("access_token") String accessToken,
		@JsonProperty("token_type") String tokenType, @JsonProperty("expires_in") Long expiresIn, String scope) {
}
