package br.com.cesbank.cesbank.dominio.contestacoes.contestacao;

import org.apache.commons.lang3.Validate;

import dev.sauloaraujo.d5.framework.dominio.IIdentificador;
import dev.sauloaraujo.d5.framework.dominio.impl.ObjetoValorRegexAbstrato;

/** Protocolo da ocorrência: ano da abertura e sequencial de 10 dígitos, AAAA-NNNNNNNNNN (F012, RN001). */
public final class Protocolo extends ObjetoValorRegexAbstrato implements IIdentificador {
	public static final int TAMANHO = 15;
	public static final long SEQUENCIAL_MAXIMO = 9_999_999_999L;
	private static final String FORMATO = "\\d{4}-\\d{10}";
	private static final String MENSAGEM = "Protocolo inválido: %s";

	public Protocolo(String valor) {
		super(valor, FORMATO, MENSAGEM);
	}

	public static Protocolo de(int ano, long sequencial) {
		Validate.isTrue(ano >= 1000 && ano <= 9999, "Ano do protocolo inválido: %s", ano);
		Validate.isTrue(sequencial >= 1 && sequencial <= SEQUENCIAL_MAXIMO, "Sequencial do protocolo inválido: %s",
				sequencial);
		return new Protocolo("%04d-%010d".formatted(ano, sequencial));
	}

	public int getAno() {
		return Integer.parseInt(toString().substring(0, 4));
	}

	public long getSequencial() {
		return Long.parseLong(toString().substring(5));
	}
}
