package br.com.cesbank.cesbank.aplicacao.favoritos.favorito;

import br.com.cesbank.cesbank.dominio.favoritos.favorito.*;
import br.com.cesbank.cesbank.dominio.favoritos.favorito.spi.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IContaBancariaRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.*;
import java.time.Instant;
import java.util.*;
import org.apache.commons.lang3.Validate;

/** Orquestra F008/F002; a F002 permanece responsável por todos os efeitos financeiros. */
public final class TransferenciaFavoritoServico {
  private final FavoritoServico favoritos;
  private final TransferenciaServico transferencias;
  private final IDestinoFavoritoConsulta destinos;
  private final IContaBancariaRepositorio contas;

  public TransferenciaFavoritoServico(
      FavoritoServico favoritos,
      TransferenciaServico transferencias,
      IDestinoFavoritoConsulta destinos,
      IContaBancariaRepositorio contas) {
    this.favoritos = Objects.requireNonNull(favoritos);
    this.transferencias = Objects.requireNonNull(transferencias);
    this.destinos = Objects.requireNonNull(destinos);
    this.contas = Objects.requireNonNull(contas);
  }

  public record Previa(
      DestinoValidado destino, Optional<PreviaTransferencia> recebedor, boolean invalido) {
    public Previa {
      Objects.requireNonNull(destino);
      Objects.requireNonNull(recebedor);
      Validate.isTrue(invalido == recebedor.isEmpty(), "Prévia inconsistente");
    }
  }

  public record Resultado(Optional<Transferencia> transferencia, boolean invalido) {
    public Resultado {
      Objects.requireNonNull(transferencia);
      Validate.isTrue(invalido == transferencia.isEmpty(), "Resultado inconsistente");
    }
  }

  public record Pedido(
      IdRequisicao idRequisicao,
      ContaBancariaIdentificador contaOrigem,
      Dinheiro valor,
      DestinoValidado destinoConfirmado,
      boolean confirmado) {
    public Pedido {
      Objects.requireNonNull(idRequisicao);
      Objects.requireNonNull(contaOrigem);
      Objects.requireNonNull(valor);
      Objects.requireNonNull(destinoConfirmado);
      Validate.isTrue(valor.isPositivo(), "Valor deve ser positivo");
      Validate.isTrue(confirmado, TransferenciaServico.SEM_CONFIRMACAO);
    }
  }

  public Previa previsualizar(
      FavoritoIdentificador id, ContaBancariaIdentificador origem, Instant instante) {
    Objects.requireNonNull(origem);
    Objects.requireNonNull(instante);

    var retrato = favoritos.paraUso(Objects.requireNonNull(id));
    if (!disponivel(id, retrato, instante)) return new Previa(retrato, Optional.empty(), true);

    try {
      return new Previa(
          retrato,
          Optional.of(transferencias.previsualizar(origem, converter(retrato.destino()))),
          false);
    } catch (NoSuchElementException erro) {
      if (!disponivel(id, retrato, instante)) return new Previa(retrato, Optional.empty(), true);
      throw erro;
    }
  }

  public Resultado transferir(FavoritoIdentificador id, Pedido pedido, Instant instante) {
    Objects.requireNonNull(pedido);
    Objects.requireNonNull(instante);

    var retrato = favoritos.paraUso(Objects.requireNonNull(id));
    Validate.validState(
        retrato.destino().equals(pedido.destinoConfirmado().destino())
            && retrato
                .identificadorDestino()
                .equals(pedido.destinoConfirmado().identificadorDestino()),
        "O destino mudou. Confira e confirme novamente.");
    if (!disponivel(id, retrato, instante)) return new Resultado(Optional.empty(), true);

    Transferencia transferencia;
    try {
      transferencia =
          transferencias.transferir(
              new PedidoTransferencia(
                  pedido.idRequisicao(),
                  pedido.contaOrigem(),
                  converter(retrato.destino()),
                  pedido.valor(),
                  true),
              instante);
    } catch (NoSuchElementException erro) {
      if (!disponivel(id, retrato, instante)) return new Resultado(Optional.empty(), true);
      throw erro;
    }

    var efetivo =
        contas.buscarPorIdentificador(transferencia.getContaDestino()).getDadosBancarios();
    Validate.validState(
        retrato
            .identificadorDestino()
            .equals(efetivo.instituicao() + ":" + efetivo.agencia() + ":" + efetivo.numero()),
        "O destino mudou durante a confirmação. Confira novamente.");

    return new Resultado(Optional.of(transferencia), false);
  }

  private boolean disponivel(FavoritoIdentificador id, DestinoValidado retrato, Instant instante) {
    try {
      var atual = destinos.revalidar(retrato.destino());
      Validate.validState(
          atual.identificadorDestino().equals(retrato.identificadorDestino()),
          "A conta do destino mudou. Revalide o favorito antes de transferir.");
      return true;
    } catch (DestinoFavoritoInexistenteExcecao erro) {
      favoritos.registrarResultadoInterno(
          new ResultadoUsoFavorito(
              favoritos.clienteAutenticado(), id, retrato.destino(), instante, true));
      return false;
    }
  }

  private static DestinoTransferencia converter(DestinoFavorito destino) {
    if (destino.tipo() == TipoDestinoFavorito.CONTA)
      return DestinoTransferencia.porDadosBancarios(
          new DadosBancarios(
              destino.instituicao().orElseThrow(),
              destino.agencia().orElseThrow(),
              destino.conta().orElseThrow()));
    var tipo =
        switch (destino.tipoChave().orElseThrow()) {
          case "TELEFONE" -> TipoChavePix.PHONE;
          case "ALEATORIA" -> TipoChavePix.EVP;
          default -> TipoChavePix.valueOf(destino.tipoChave().orElseThrow());
        };
    return DestinoTransferencia.porChave(tipo, destino.chave().orElseThrow());
  }
}
