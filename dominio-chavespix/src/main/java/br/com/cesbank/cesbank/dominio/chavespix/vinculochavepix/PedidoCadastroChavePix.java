package br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.util.*;
import org.apache.commons.lang3.Validate;

public record PedidoCadastroChavePix(
    String requestId,
    String conta,
    TipoChavePix tipo,
    Optional<String> valor,
    MotivoOperacaoChavePix motivo)
    implements IObjetoValor {
  public PedidoCadastroChavePix {
    var identificador = UUID.fromString(Objects.requireNonNull(requestId));
    Validate.isTrue(identificador.version() == 4, "requestId deve ser UUID v4");
    requestId = identificador.toString();
    conta = Validate.notBlank(conta, "Conta obrigatória");
    Objects.requireNonNull(tipo);
    valor = Objects.requireNonNull(valor).map(v -> Validate.notBlank(v, "Valor obrigatório"));
    Objects.requireNonNull(motivo);
    Validate.isTrue(
        (tipo == TipoChavePix.ALEATORIA) == valor.isEmpty(),
        "Chave aleatória é gerada pelo sistema; os demais tipos exigem valor");
  }
}