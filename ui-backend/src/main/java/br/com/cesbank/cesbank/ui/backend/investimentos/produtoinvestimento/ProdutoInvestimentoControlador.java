package br.com.cesbank.cesbank.ui.backend.investimentos.produtoinvestimento;

import br.com.cesbank.cesbank.aplicacao.investimentos.produtoinvestimento.*;
import br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento.*;
import dev.sauloaraujo.d5.framework.dominio.impl.AgregadoAutorizacoes;
import dev.sauloaraujo.d5.framework.ui.*;
import java.util.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(Backend.PREFIXO + "investimentos/produto-investimento")
public class ProdutoInvestimentoControlador
    extends AgregadoControladorAbstrato<
        ProdutoInvestimentoIdentificador,
        ProdutoInvestimento,
        AgregadoAutorizacoes<ProdutoInvestimento>,
        ProdutoInvestimentoProjecao,
        ProdutoInvestimentoConsulta> {
  private final ProdutoInvestimentoServico dominio;

  public ProdutoInvestimentoControlador(
      ProdutoInvestimentoServico dominio, ProdutoInvestimentoAplicacaoServico aplicacao) {
    super(dominio, aplicacao);
    this.dominio = Objects.requireNonNull(dominio);
  }

  @Override
  @GetMapping("inclusao")
  public Object inclusao() {
    return Map.of(
        "tiposAtivo", TipoAtivo.values(),
        "tiposRentabilidade", TipoRentabilidade.values(),
        "liquidez", Liquidez.values(),
        "autorizacoes", dominio.criarAutorizacoes(Optional.empty()));
  }
}
