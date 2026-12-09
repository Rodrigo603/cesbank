package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria;

import br.com.cesbank.cesbank.aplicacao.cadastro.solicitacaoaberturaconta.spi.IAprovacoesConjuntas;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.Instant;
import java.util.*;
import org.springframework.stereotype.Component;
import org.springframework.transaction.*;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Registro independente do pedido; consumo participa da transação do saldo e é desfeito no
 * rollback.
 */
@Component
public class AutorizacaoDebitoConjuntoAdaptador
    implements IAutorizacaoDebitoConjunto, IAprovacoesConjuntas {
  private final IAprovacaoDebitoConjuntoRepositorioJpa jpa;
  private final PlatformTransactionManager transacoes;
  private final IContaBancariaRepositorioJpa contas;
  private final Optional<IContextoDebitoConjunto> contexto;

  public AutorizacaoDebitoConjuntoAdaptador(
      IAprovacaoDebitoConjuntoRepositorioJpa jpa,
      PlatformTransactionManager transacoes,
      Optional<IContextoDebitoConjunto> contexto,
      IContaBancariaRepositorioJpa contas) {
    this.contas = Objects.requireNonNull(contas);
    this.jpa = Objects.requireNonNull(jpa);
    this.transacoes = Objects.requireNonNull(transacoes);
    this.contexto = Objects.requireNonNull(contexto);
  }

  private static String hash(String texto) {
    try {
      return HexFormat.of()
          .formatHex(
              MessageDigest.getInstance("SHA-256").digest(texto.getBytes(StandardCharsets.UTF_8)));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }

  @Override
  public void autorizar(ContaBancaria conta, String referencia, Dinheiro valor) {
    var idConta = conta.getIdentificador().orElseThrow().toString();
    var c =
        contexto
            .flatMap(IContextoDebitoConjunto::atual)
            .orElse(
                new IContextoDebitoConjunto.Contexto(
                    "rotina:" + referencia + ":" + valor.valor().toPlainString(),
                    referencia,
                    "rotina",
                    "Execução automática"));
    var id = hash(idConta + "|" + c.identificador());
    var nova = new TransactionTemplate(transacoes);
    nova.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    nova.executeWithoutResult(t -> {
      if (!jpa.existsById(id))
        jpa.saveAndFlush(
            new AprovacaoDebitoConjuntoJpa(
                id,
                idConta,
                referencia,
                c.assinatura(),
                c.solicitante(),
                c.caminho(),
                valor,
                conta.clientesTitulares()));
    });
    var registro = jpa.bloquear(id).orElseThrow();
    registro.validar(c.assinatura(), c.solicitante(), valor, conta.clientesTitulares());
    var d = registro.paraDominio();
    if (!d.todosAprovaram()) throw new DebitoConjuntoPendenteExcecao(id);
    d.consumir();
    registro.atualizar(d);
    jpa.save(registro);
  }

  @Override
  public List<Pendente> listar(String cliente) {
    return Objects.requireNonNull(
        new TransactionTemplate(transacoes)
            .execute(t ->
                jpa.doTitular(cliente).stream()
                    .map(a -> {
                      var conta =
                          contas.findById(Long.valueOf(a.getConta())).orElseThrow().paraDominio();
                      var dados = conta.getDadosBancarios();
                      return a.projecao(
                          "Agência " + dados.agencia() + " · Conta " + dados.numero());
                    })
                    .toList()));
  }

  @Override
  public void aprovar(String id, String cliente, String usuario, Instant instante) {
    var registro =
        jpa.bloquear(id).orElseThrow(() -> new NoSuchElementException("Aprovação inexistente"));
    var d = registro.paraDominio();
    d.aprovar(cliente, usuario, instante);
    registro.atualizar(d);
    jpa.save(registro);
  }
}
