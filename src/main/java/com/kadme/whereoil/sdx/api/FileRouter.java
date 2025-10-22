package com.kadme.whereoil.sdx.api;

import static org.springframework.web.reactive.function.server.RequestPredicates.GET;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.ServerResponse;

/**
 * Rutas o endpoints
 * 
 * @author MarkoPortatil
 * @version 1.0.0
 * @since 13/08/2025
 */
@Configuration
public class FileRouter {

	/**
	 * Rutas
	 * @param handler
	 * @return
	 */
	@Bean
	RouterFunction<ServerResponse> routes(FileHandler handler) {
		return org.springframework.web.reactive.function.server.RouterFunctions
				.route(GET("/api/files/{projectId}/{fileId}"), handler::handle);
	}
}
