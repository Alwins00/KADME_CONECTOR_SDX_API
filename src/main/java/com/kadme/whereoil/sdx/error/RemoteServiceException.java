package com.kadme.whereoil.sdx.error;

/**
 * 
 * @author MarkoPortatil
 * @version 1.0.0
 * @since 13/08/2025
 */
public class RemoteServiceException extends RuntimeException {
	private final int status;

	public RemoteServiceException(String message, int status) {
		super(message);
		this.status = status;
	}

	public int getStatus() {
		return status;
	}
}
