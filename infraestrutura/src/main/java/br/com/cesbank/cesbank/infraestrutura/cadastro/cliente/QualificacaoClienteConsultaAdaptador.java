package br.com.cesbank.cesbank.infraestrutura.cadastro.cliente;

import br.com.cesbank.cesbank.dominio.cadastro.cliente.*;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.spi.*;
import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.spi.IReferenciasCadastrais;
import dev.sauloaraujo.d5.framework.dominio.AgregadoInexistenteExcecao;
import java.util.Objects;
import org.springframework.stereotype.Component;

@Component
public final class QualificacaoClienteConsultaAdaptador implements IQualificacaoClienteConsulta {
  private final IClienteRepositorio clientes;
  private final IReferenciasCadastrais referencias;

  public QualificacaoClienteConsultaAdaptador(
      IClienteRepositorio clientes, IReferenciasCadastrais referencias) {
    this.clientes = Objects.requireNonNull(clientes);
    this.referencias = Objects.requireNonNull(referencias);
  }

  @Override
  public QualificacaoVigente consultar(ClienteIdentificador cliente) {
    Objects.requireNonNull(cliente);
    final Cliente cadastrado;
    try {
      cadastrado = clientes.buscarPorIdentificador(cliente);
    } catch (AgregadoInexistenteExcecao e) {
      throw new IllegalStateException(
          "Integração pendente: qualificação indisponível para cliente não cadastrado", e);
    }
    var qualificacao = cadastrado.getQualificacao();
    return new QualificacaoVigente(qualificacao, referencias.limitesPara(qualificacao));
  }
}
