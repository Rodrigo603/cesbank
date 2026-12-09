package br.com.cesbank.cesbank.infraestrutura.documentacaobancaria.solicitacaoemissao;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.NaturezaLancamento;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.TipoLancamento;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.lancamentoconta.LancamentoContaJpa;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.transferencia.TransferenciaJpa;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

/** Consultas da F014 sobre registros existentes, sem expor comandos de escrita. */
public interface IDocumentoLancamentoLeituraJpa extends Repository<LancamentoContaJpa, Long> {
  interface ComprovanteBoletoLeitura {
    String getAgencia();
    String getNumero();
    String getTitular();

    String getBeneficiario();
    String getLinhaDigitavel();

    Instant getInstante();
    BigDecimal getValor();
    BigDecimal getNominal();
    BigDecimal getMulta();
    BigDecimal getJuros();
    BigDecimal getDesconto();
    String getAutenticacao();
  }

  @Query(
      "select l from LancamentoContaJpa l where (l.conta.cliente=:cliente or exists (select t.cliente from l.conta.titulares t where t.cliente=:cliente))"
          + " and l.conta.identificador=:conta and l.instante>=:inicio and l.instante<:fim"
          + " order by l.instante,l.identificador")
  List<LancamentoContaJpa> extrato(String cliente, Long conta, Instant inicio, Instant fim);

  @Query(
      "select t from TransferenciaJpa t where t.identificador=:transacao"
          + " and (t.contaOrigem.identificador=:conta or t.contaDestino.identificador=:conta)")
  Optional<TransferenciaJpa> comprovante(Long conta, String transacao);

  @Query(
      """
      select p.agenciaOriginal as agencia, p.numeroContaOriginal as numero,
             p.titularOriginal as titular, b.beneficiario as beneficiario,
             b.linhaDigitavel as linhaDigitavel, l.instante as instante,
             l.valor as valor, p.nominal as nominal, p.multa as multa, p.juros as juros,
             p.desconto as desconto, p.codigoAutenticacao as autenticacao
      from PagamentoBoletoJpa p join p.boleto b, LancamentoContaJpa l
      where p.identificador = :pagamento and p.contaPagadora = :contaPagadora
        and l.conta.identificador = :conta and l.referencia = :referencia
        and l.tipo = :tipo and l.natureza = :natureza
        and p.agenciaOriginal is not null and p.numeroContaOriginal is not null
        and p.titularOriginal is not null
      """)
  Optional<ComprovanteBoletoLeitura> comprovanteBoleto(
      String pagamento,
      String contaPagadora,
      Long conta,
      String referencia,
      TipoLancamento tipo,
      NaturezaLancamento natureza);

  @Query(
      "select distinct t from TransferenciaJpa t left join fetch t.historico"
          + " where t.identificador in :referencias"
          + " and (t.contaOrigem.identificador=:conta or t.contaDestino.identificador=:conta)")
  List<TransferenciaJpa> comprovantesDoExtrato(Long conta, Collection<String> referencias);
}
