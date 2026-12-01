package br.com.cesbank.cesbank.aplicacao.cartoes.fatura.spi;

import br.com.cesbank.cesbank.aplicacao.cartoes.fatura.FaturaConsulta;
import br.com.cesbank.cesbank.aplicacao.cartoes.fatura.FaturaProjecao;

import dev.sauloaraujo.d5.framework.aplicacao.spi.IAgregadoAplicacaoRepositorio;

public interface IFaturaAplicacaoRepositorio extends IAgregadoAplicacaoRepositorio<FaturaProjecao, FaturaConsulta> {
}
