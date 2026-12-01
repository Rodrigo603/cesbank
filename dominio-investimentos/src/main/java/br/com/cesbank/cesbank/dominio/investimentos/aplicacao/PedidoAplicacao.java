package br.com.cesbank.cesbank.dominio.investimentos.aplicacao;

import br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento.ProdutoInvestimentoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.util.*;
import org.apache.commons.lang3.Validate;

public record PedidoAplicacao(
    ProdutoInvestimentoIdentificador produto,
    ContaBancariaIdentificador conta,
    Optional<Dinheiro> valor,
    Optional<Long> quantidade)
    implements IObjetoValor {
  public PedidoAplicacao {
    Objects.requireNonNull(produto);
    Objects.requireNonNull(conta);
    Objects.requireNonNull(valor);
    Objects.requireNonNull(quantidade);
    Validate.isTrue(
        valor.isPresent() != quantidade.isPresent(),
        "Informe o valor (renda fixa) ou a quantidade (ações)");
    valor.ifPresent(v -> Validate.isTrue(v.isPositivo(), "O valor deve ser maior que zero"));
    quantidade.ifPresent(q -> Validate.isTrue(q > 0, "A quantidade deve ser maior que zero"));
  }
}
