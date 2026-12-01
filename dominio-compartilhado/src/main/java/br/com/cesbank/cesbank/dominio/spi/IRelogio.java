package br.com.cesbank.cesbank.dominio.spi;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/**
 * Data e hora de negócio. As regras que dependem de prazos consultam o relógio em vez de
 * LocalDateTime.now(), o que permite controlar o tempo nos testes e na demonstração.
 */
public interface IRelogio {
	ZoneId FUSO_HORARIO = ZoneId.of("America/Recife");

	LocalDateTime agora();

	default LocalDate hoje() {
		return agora().toLocalDate();
	}

	default ZonedDateTime agoraNoFuso() {
		return agora().atZone(FUSO_HORARIO);
	}
}
