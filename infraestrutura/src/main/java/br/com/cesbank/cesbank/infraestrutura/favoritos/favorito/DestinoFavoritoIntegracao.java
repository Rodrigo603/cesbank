package br.com.cesbank.cesbank.infraestrutura.favoritos.favorito;

import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.ChavePix;
import br.com.cesbank.cesbank.dominio.favoritos.favorito.*;
import br.com.cesbank.cesbank.dominio.favoritos.favorito.spi.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IContaBancariaRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.TipoChavePix;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.spi.IChavePixConsulta;
import java.util.*;
import org.apache.commons.lang3.Validate;

public final class DestinoFavoritoIntegracao implements IDestinoFavoritoConsulta {
  private final IChavePixConsulta chaves;
  private final IContaBancariaRepositorio contas;

  public DestinoFavoritoIntegracao(IChavePixConsulta chaves, IContaBancariaRepositorio contas) {
    this.chaves = Objects.requireNonNull(chaves);
    this.contas = Objects.requireNonNull(contas);
  }

  @Override
  public DestinoValidado validar(DestinoFavorito destino) {
    return consultar(Objects.requireNonNull(destino), false);
  }

  @Override
  public DestinoValidado revalidar(DestinoFavorito destino) {
    return consultar(Objects.requireNonNull(destino), true);
  }

  private DestinoValidado consultar(DestinoFavorito destino, boolean confirmarExistencia) {
    if (destino.tipo() == TipoDestinoFavorito.PIX) {
      var tipo = destino.tipoChave().orElseThrow();
      var chave =
          new ChavePix(
              br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.TipoChavePix.valueOf(tipo),
              destino.chave().orElseThrow());
      try {
        var dados = chaves.resolver(tipoTransferencia(tipo), chave.valor());
        var conta = contas.buscarPorDadosBancarios(dados);
        Validate.validState(conta.isAtiva(), "Destino temporariamente indisponível");
        return new DestinoValidado(
            DestinoFavorito.pix(tipo, chave.valor()),
            identidade(dados),
            Optional.of(conta.getTitular().nomeAbreviado()));
      } catch (NoSuchElementException erro) {
        throw new DestinoFavoritoInexistenteExcecao();
      }
    }
    var dados =
        new DadosBancarios(
            destino.instituicao().orElseThrow(),
            destino.agencia().orElseThrow(),
            destino.conta().orElseThrow());
    var documento = destino.documento().orElseThrow().toUpperCase(Locale.ROOT);
    new ChavePix(
        documento.length() == 11
            ? br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.TipoChavePix.CPF
            : br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.TipoChavePix.CNPJ,
        documento);
    var normalizado =
        new DestinoFavorito(
            TipoDestinoFavorito.CONTA,
            Optional.empty(),
            Optional.empty(),
            Optional.of(dados.instituicao()),
            Optional.of(dados.agencia()),
            Optional.of(dados.numero()),
            Optional.of(documento));
    if (!confirmarExistencia)
      return new DestinoValidado(normalizado, identidade(dados), Optional.empty());
    try {
      var conta = contas.buscarPorDadosBancarios(dados);
      Validate.validState(conta.isAtiva(), "Destino temporariamente indisponível");
      Validate.isTrue(
          conta.getTitular().documento().equalsIgnoreCase(documento),
          "Documento não corresponde ao titular");
      return new DestinoValidado(
          normalizado, identidade(dados), Optional.of(conta.getTitular().nomeAbreviado()));
    } catch (NoSuchElementException erro) {
      throw new DestinoFavoritoInexistenteExcecao();
    }
  }

  private static String identidade(DadosBancarios dados) {
    return dados.instituicao() + ":" + dados.agencia() + ":" + dados.numero();
  }

  private static TipoChavePix tipoTransferencia(String tipo) {
    return switch (tipo) {
      case "TELEFONE" -> TipoChavePix.PHONE;
      case "ALEATORIA" -> TipoChavePix.EVP;
      default -> TipoChavePix.valueOf(tipo);
    };
  }
}
