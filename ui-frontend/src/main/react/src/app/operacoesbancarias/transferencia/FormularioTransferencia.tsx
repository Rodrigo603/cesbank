import { useForm } from 'react-hook-form';
import type { Destino, FormaDestino, Inclusao, TipoChavePix } from './transferencia.api';
import { formatarValor, nomesChave, nomesForma, normalizarValor } from './transferencia.api';
import estilos from './transferencia.module.css';

export interface DadosFormulario {
  contaOrigem: string;
  destino: Destino;
  valor: string;
}
interface Campos {
  contaOrigem: string;
  forma: FormaDestino;
  tipoChave: TipoChavePix;
  chave: string;
  instituicao: string;
  agencia: string;
  numero: string;
  valor: string;
}
interface Props {
  referencias: Inclusao;
  ocupado: boolean;
  avancar: (dados: DadosFormulario) => void;
}
export function FormularioTransferencia({ referencias, ocupado, avancar }: Props) {
  const contas = referencias.contas.projecoes.filter((c) => c.ativa);
  const {
    register,
    watch,
    handleSubmit,
    formState: { errors },
  } = useForm<Campos>({
    shouldUnregister: true,
    defaultValues: {
      contaOrigem: contas[0]?.identificador ?? '',
      forma: 'CHAVE_PIX',
      tipoChave: 'CPF',
      chave: '',
      instituicao: '12345678',
      agencia: '',
      numero: '',
      valor: '',
    },
  });
  const forma = watch('forma');
  const obrigatorio = (v: string) => !!v.trim() || 'Campo obrigatório';
  return (
    <form
      className={estilos['cartao']}
      noValidate
      onSubmit={handleSubmit((d) =>
        avancar({
          contaOrigem: d.contaOrigem,
          valor: normalizarValor(d.valor) ?? d.valor,
          destino:
            d.forma === 'CHAVE_PIX'
              ? { forma: 'CHAVE_PIX', tipoChave: d.tipoChave, chave: d.chave.trim() }
              : {
                  forma: 'DADOS_BANCARIOS',
                  dadosBancarios: {
                    instituicao: d.instituicao.trim(),
                    agencia: d.agencia.trim(),
                    numero: d.numero.trim(),
                  },
                },
        }),
      )}
    >
      <fieldset className={estilos['campos']} disabled={ocupado}>
        <label>
          Conta de origem
          <select {...register('contaOrigem', { validate: obrigatorio })}>
            {contas.map((c) => (
              <option key={c.identificador} value={c.identificador}>
                Ag. {c.agencia} · Conta {c.numero} · disponível{' '}
                {formatarValor(c.saldoDisponivel, c.moeda)}
              </option>
            ))}
          </select>
        </label>
        {contas.length === 0 && <p role="alert">Nenhuma conta ativa disponível.</p>}
        <label>
          Informar destino por
          <select {...register('forma')}>
            {referencias.formas.map((f) => (
              <option key={f} value={f}>
                {nomesForma[f]}
              </option>
            ))}
          </select>
        </label>
        {forma === 'CHAVE_PIX' ? (
          <>
            <label>
              Tipo de chave
              <select {...register('tipoChave')}>
                {referencias.tiposChave.map((t) => (
                  <option key={t} value={t}>
                    {nomesChave[t]}
                  </option>
                ))}
              </select>
            </label>
            <label>
              Chave Pix
              <input {...register('chave', { validate: obrigatorio, maxLength: 77 })} />
              {errors.chave && <span className={estilos['erroCampo']}>Informe a chave.</span>}
            </label>
          </>
        ) : (
          <>
            <label>
              Instituição (código de 8 dígitos)
              <input
                inputMode="numeric"
                {...register('instituicao', { pattern: /^[0-9]{8}$/ })}
              />
              {errors.instituicao && (
                <span className={estilos['erroCampo']}>Use 8 dígitos.</span>
              )}
            </label>
            <label>
              Agência
              <input inputMode="numeric" {...register('agencia', { pattern: /^[0-9]{1,4}$/ })} />
              {errors.agencia && (
                <span className={estilos['erroCampo']}>Use de 1 a 4 dígitos.</span>
              )}
            </label>
            <label>
              Número da conta
              <input inputMode="numeric" {...register('numero', { pattern: /^[0-9]{1,20}$/ })} />
              {errors.numero && (
                <span className={estilos['erroCampo']}>Use de 1 a 20 dígitos.</span>
              )}
            </label>
          </>
        )}
        <label>
          Valor (R$)
          <input
            inputMode="decimal"
            placeholder="0,00"
            {...register('valor', {
              validate: (v) => {
                const normalizado = normalizarValor(v);
                if (!normalizado) return 'Informe um valor com até duas casas decimais';
                return /^0+\.00$/.test(normalizado) ? 'O valor deve ser maior que zero' : true;
              },
            })}
          />
          {errors.valor && <span className={estilos['erroCampo']}>{errors.valor.message}</span>}
        </label>
        <p>
          Limites máximos do sistema: por transação {formatarValor(referencias.tetos.porTransacao)},
          diário {formatarValor(referencias.tetos.diario)} e entre 20h e 6h{' '}
          {formatarValor(referencias.tetos.noturno)}.
        </p>
      </fieldset>
      <div className={estilos['acoes']}>
        <button type="submit" disabled={ocupado || contas.length === 0}>
          Continuar
        </button>
      </div>
    </form>
  );
}
