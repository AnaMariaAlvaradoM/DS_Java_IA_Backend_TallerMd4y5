package com.devsenior.sillon;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationEnvironmentPreparedEvent;
import org.springframework.context.ApplicationListener;

@SpringBootApplication
public class SillonApplication {

	private static final Logger log = LoggerFactory.getLogger(SillonApplication.class);

	public static void main(String[] args) {
		SpringApplication aplicacion = new SpringApplication(SillonApplication.class);
		aplicacion.addListeners((ApplicationListener<ApplicationEnvironmentPreparedEvent>) evento -> {
			String url = evento.getEnvironment().resolvePlaceholders("${spring.datasource.url}");
			String usuario = evento.getEnvironment().resolvePlaceholders("${spring.datasource.username}");
			String clave = evento.getEnvironment().resolvePlaceholders("${spring.datasource.password}");
			StringBuilder nombres = new StringBuilder();
			System.getenv().forEach((nombre, valor) -> {
				if (nombre.startsWith("SPRING_DATASOURCE")) {
					nombres.append('\'').append(nombre).append("'(").append(nombre.length()).append(") ");
				}
			});
			log.info("[DIAG] url='{}' usuario='{}' usuario_largo={} password_largo={} env={}",
					url, usuario, usuario.length(), clave.length(), nombres.toString().trim());
		});
		aplicacion.run(args);
	}

}
