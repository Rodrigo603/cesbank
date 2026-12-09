package br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.spi.ISolicitacaoAberturaContaRepositorio;
import dev.sauloaraujo.d5.framework.dominio.impl.AgregadoAutorizacoes;
import dev.sauloaraujo.d5.framework.dominio.spi.*;
import io.cucumber.java.pt.*;
import java.util.Optional;

public class AcessoAberturaStepDefinitions {
  private ISegurancaServico seguranca;
  private AgregadoAutorizacoes<SolicitacaoAberturaConta> autorizacoes;

  @Dado("que sou um novo cliente sem sessão autenticada")
  public void novoCliente() {
    seguranca = mock(ISegurancaServico.class);
    when(seguranca.possuiAutorizacao(anyString()))
        .thenThrow(new NaoAutenticadoExcecao("Sem sessão"));
  }

  @Quando("consulto as autorizações de abertura de conta")
  public void consultar() {
    autorizacoes =
        new SolicitacaoAberturaContaServico(
                seguranca, mock(ISolicitacaoAberturaContaRepositorio.class))
            .criarAutorizacoes(Optional.empty());
  }

  @Entao("posso incluir a solicitação sem buscar alterar ou excluir cadastros")
  public void verificar() {
    assertTrue(autorizacoes.getIncluir());
    assertFalse(autorizacoes.getBuscar());
    assertFalse(autorizacoes.getAlterar());
    assertFalse(autorizacoes.getExcluir());
  }
}
