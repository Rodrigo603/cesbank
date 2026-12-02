package br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import org.apache.commons.lang3.Validate;

public record PoliticaTentativas(int maximo, int intervaloMinutos) implements IObjetoValor {
  public PoliticaTentativas {
    Validate.isTrue(maximo > 0 && maximo <= 100, "Tentativas entre 1 e 100");
    Validate.isTrue(
        intervaloMinutos > 0 && intervaloMinutos <= 1440, "Intervalo entre 1 e 1440 minutos");
  }
}
