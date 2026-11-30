package br.com.cesbank.cesbank.dominio.agendamentos.agendamento.spi;

import java.time.LocalDate;

/** Calendário oficial adotado pelo grupo; inclui feriados nacionais e locais aplicáveis. */
public interface ICalendarioBancario {
  boolean diaUtil(LocalDate data);
}
