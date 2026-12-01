package br.com.cesbank.cesbank.dominio.contestacoes.contestacao;

/** Observador das mudanças de situação da ocorrência (padrão Observer). */
public interface IContestacaoAlteradaObserver {
	void observarContestacaoAlterada(ContestacaoAlterada evento);
}
