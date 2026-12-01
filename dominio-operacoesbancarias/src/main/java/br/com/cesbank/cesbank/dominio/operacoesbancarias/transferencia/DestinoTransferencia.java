package br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.DadosBancarios;
import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.util.*;
import org.apache.commons.lang3.Validate;

public record DestinoTransferencia(
    FormaDestino forma,
    Optional<TipoChavePix> tipoChave,
    Optional<String> chave,
    Optional<DadosBancarios> dadosBancarios)
    implements IObjetoValor {
  public DestinoTransferencia {
    Objects.requireNonNull(forma);
    Objects.requireNonNull(tipoChave);
    Objects.requireNonNull(chave);
    Objects.requireNonNull(dadosBancarios);
    if (forma == FormaDestino.CHAVE_PIX) {
      Validate.isTrue(
          tipoChave.isPresent() && chave.isPresent() && dadosBancarios.isEmpty(),
          "Informe somente o tipo e o valor da chave Pix");
      chave = Optional.of(tipoChave.orElseThrow().normalizar(chave.orElseThrow()));
    } else {
      Validate.isTrue(
          dadosBancarios.isPresent() && tipoChave.isEmpty() && chave.isEmpty(),
          "Informe somente instituição, agência e número da conta");
    }
  }

  public static DestinoTransferencia porChave(TipoChavePix tipo, String chave) {
    return new DestinoTransferencia(
        FormaDestino.CHAVE_PIX, Optional.of(tipo), Optional.of(chave), Optional.empty());
  }

  public static DestinoTransferencia porDadosBancarios(DadosBancarios dados) {
    return new DestinoTransferencia(
        FormaDestino.DADOS_BANCARIOS, Optional.empty(), Optional.empty(), Optional.of(dados));
  }
}
