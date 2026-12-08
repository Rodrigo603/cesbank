package br.com.cesbank.cesbank.aplicacao.cadastro.solicitacaoaberturaconta.spi;

import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.SubtipoContaSolicitada;
import java.util.*;
import org.apache.commons.lang3.Validate;

public interface IInformacoesAberturaContaConsulta {
  record Informacoes(
      String versaoTermos,
      String termosUso,
      String versaoPrivacidade,
      String privacidade,
      Set<SubtipoContaSolicitada> subtiposDisponiveis,
      String avisoSubtipos) {
    public Informacoes {
      Validate.notBlank(versaoTermos);
      Validate.notBlank(termosUso);
      Validate.notBlank(versaoPrivacidade);
      Validate.notBlank(privacidade);
      subtiposDisponiveis = Set.copyOf(subtiposDisponiveis);
      Objects.requireNonNull(avisoSubtipos);
    }
  }

  Informacoes informacoes();
}
