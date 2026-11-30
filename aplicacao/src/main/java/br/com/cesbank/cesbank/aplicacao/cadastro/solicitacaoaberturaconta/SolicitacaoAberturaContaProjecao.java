package br.com.cesbank.cesbank.aplicacao.cadastro.solicitacaoaberturaconta;

import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.*;
import dev.sauloaraujo.d5.framework.aplicacao.IProjecao;
import java.util.*;

public record SolicitacaoAberturaContaProjecao(
    String identificador,
    String requisicao,
    String situacao,
    String nomeExibido,
    Optional<DecisaoCadastro> decisao,
    Optional<String> conta)
    implements IProjecao<SolicitacaoAberturaConta> {
  public static SolicitacaoAberturaContaProjecao de(SolicitacaoAberturaConta s) {
    return new SolicitacaoAberturaContaProjecao(
        s.getIdentificador().orElseThrow().toString(),
        s.getRequisicao(),
        s.getSituacao().name(),
        s.criarCliente().nomeExibido(),
        s.getDecisao(),
        s.getContaCriada());
  }
}
