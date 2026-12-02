package br.com.cesbank.cesbank.dominio.agendamentos.agendamento;

import br.com.cesbank.cesbank.dominio.agendamentos.agendamento.spi.ICalendarioBancario;
import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.time.*;
import java.util.*;
import org.apache.commons.lang3.Validate;

public record RegraRecorrencia(
    LocalDate inicio,
    Frequencia frequencia,
    Optional<Integer> quantidade,
    Optional<LocalDate> fim,
    boolean diaUtilAnterior)
    implements IObjetoValor {
  public RegraRecorrencia {
    Objects.requireNonNull(inicio);
    Objects.requireNonNull(frequencia);
    Objects.requireNonNull(quantidade);
    Objects.requireNonNull(fim);
    if (frequencia == Frequencia.AVULSA) {
      Validate.isTrue(
          quantidade.isEmpty() && fim.isEmpty(), "Avulso não possui término de recorrência");
    } else {
      Validate.isTrue(
          quantidade.isPresent() != fim.isPresent(), "Informe quantidade ou data-limite");
      quantidade.ifPresent(n -> Validate.isTrue(n > 0, "Quantidade positiva obrigatória"));
      fim.ifPresent(d -> Validate.isTrue(!d.isBefore(inicio), "Término anterior ao início"));
    }
  }

  public List<LocalDate> datas() {
    var datas = new ArrayList<LocalDate>();
    int limite = frequencia == Frequencia.AVULSA ? 1 : quantidade.orElse(Integer.MAX_VALUE);
    for (int i = 0; i < limite; i++) {
      LocalDate data =
          switch (frequencia) {
            case AVULSA -> inicio;
            case DIARIA -> inicio.plusDays(i);
            case SEMANAL -> inicio.plusWeeks(i);
            case MENSAL -> inicio.plusMonths(i);
          };
      if (fim.isPresent() && data.isAfter(fim.orElseThrow())) break;
      datas.add(data);
    }
    return List.copyOf(datas);
  }

  public LocalDate ajustar(LocalDate data, LocalDate hoje, ICalendarioBancario calendario) {
    Objects.requireNonNull(data);
    Objects.requireNonNull(hoje);
    Objects.requireNonNull(calendario);
    Validate.isTrue(data.isAfter(hoje), "Data nominal deve ser futura");
    LocalDate ajustada = data;
    for (int i = 0; i <= 366; i++) {
      if (calendario.diaUtil(ajustada)) {
        Validate.isTrue(ajustada.isAfter(hoje), "Data ajustada deve ser futura");
        return ajustada;
      }
      ajustada = ajustada.plusDays(diaUtilAnterior ? -1 : 1);
    }
    throw new IllegalStateException("Calendário não encontrou dia útil");
  }
}
