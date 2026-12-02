package br.com.cesbank.cesbank.infraestrutura.contestacoes.contestacao;

import java.math.BigDecimal;
import java.time.Instant;

import org.jspecify.annotations.Nullable;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.FormaDestino;

/** Linha da consulta das transferências da F002 que o cliente pode contestar. */
public record TransferenciaContestavelJpa(String identificador, Instant criadaEm, BigDecimal valor, FormaDestino forma,
		@Nullable String recebedor) {
}
