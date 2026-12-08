import { useForm } from 'react-hook-form';
import type { Conta } from '../../operacoesbancarias/transferencia/transferencia.api';
import type {
  Frequencia,
  TipoPagamento,
  Pagamento,
  Pedido,
  Ocorrencia,
  Referencias,
} from './agendamento.api';
import { nomesFrequencia, nomesTipo } from './agendamento.api';
import estilos from './agendamento.module.css';

interface Campos {
  conta: string;
  tipo: TipoPagamento;
  destino: string;
  valor: string;
  data: string;
  frequencia: Frequencia;
  termino: 'quantidade' | 'data';
  quantidade: string;
  fim: string;
  diaUtilAnterior: boolean;
}

interface Props {
  contas?: Conta[];
  referencias: Referencias;
  existente?: Ocorrencia;
  ocupado: boolean;
  enviar: (dados: Omit<Pedido, 'requisicao'> | Pagamento) => void;
}

export function FormularioPagamento({ referencias, existente, ocupado, enviar, contas }: Props) {
  const {
    register,
    handleSubmit,
    watch,
    formState: { errors },
  } = useForm<Campos>({
    defaultValues: {
      conta: '',
      tipo: existente?.tipo ?? 'PIX',
      destino: existente?.destino ?? '',
      valor: existente?.valor ?? '',
      data: existente?.nominal ?? '',
      frequencia: 'AVULSA',
      termino: 'quantidade',
      quantidade: '3',
      fim: '',
      diaUtilAnterior: false,
    },
  });
  const frequencia = watch('frequencia');
  const termino = watch('termino');
  const tipo = watch('tipo');
  const rotuloDestino =
    tipo === 'PIX'
      ? 'Chave Pix do destinatário'
      : tipo === 'BOLETO'
        ? 'Identificador do boleto'
        : 'Destino bancário validado';
  return (
    <form
      className={estilos['cartao']}
      onSubmit={handleSubmit((d) => {
        const pagamento: Pagamento = {
          tipo: d.tipo,
          destino: d.destino.trim(),
          valor: d.valor.replace(',', '.'),
          data: d.data,
        };
        enviar(
          existente
            ? pagamento
            : {
                ...pagamento,
                conta: d.conta.trim(),
                frequencia: d.frequencia,
                diaUtilAnterior: d.diaUtilAnterior,
                ...(d.frequencia === 'AVULSA'
                  ? {}
                  : d.termino === 'quantidade'
                    ? { quantidade: Number(d.quantidade) }
                    : { fim: d.fim }),
              },
        );
      })}
      noValidate
    >
      <fieldset disabled={ocupado} className={estilos['campos']}>
        {!existente && (
          <label>
            Conta de origem
            {contas ? (
              <select {...register('conta', { required: true })}>
                <option value="">Selecione</option>
                {contas.map((c) => (
                  <option key={c.identificador} value={c.identificador}>
                    Agência {c.agencia} · Conta {c.numero}
                  </option>
                ))}
              </select>
            ) : (
              <input {...register('conta', { required: true, maxLength: 100 })} />
            )}
          </label>
        )}
        <label>
          Tipo de pagamento
          <select {...register('tipo')}>
            {referencias.tipos.map((t) => (
              <option key={t} value={t}>
                {nomesTipo[t]}
              </option>
            ))}
          </select>
        </label>
        <label>
          {rotuloDestino}
          <input
            {...register('destino', {
              required: true,
              maxLength: 500,
              validate: (v) => !!v.trim(),
            })}
          />
        </label>
        {tipo !== 'PIX' && (
          <p className={estilos['ajuda']}>
            Use a referência do destino ou boleto fornecida pelo módulo de operações bancárias.
          </p>
        )}
        <label>
          Valor (R$)
          <input
            inputMode="decimal"
            {...register('valor', {
              required: true,
              pattern: /^\d{1,15}([.,]\d{1,2})?$/,
              validate: (v) => /[1-9]/.test(v),
            })}
          />
        </label>
        <label>
          Data de execução
          <input
            type="date"
            {...register('data', {
              required: true,
              validate: (v) => v > referencias.hoje || existente?.nominal === v,
            })}
          />
        </label>
        {!existente && (
          <>
            <label className={estilos['linha']}>
              <input type="checkbox" {...register('diaUtilAnterior')} /> Usar o dia útil anterior
              quando a data não for útil
            </label>
            <label>
              Recorrência
              <select {...register('frequencia')}>
                {referencias.frequencias.map((f) => (
                  <option key={f} value={f}>
                    {nomesFrequencia[f]}
                  </option>
                ))}
              </select>
            </label>
            {frequencia !== 'AVULSA' && (
              <>
                <label>
                  Término
                  <select {...register('termino')}>
                    <option value="quantidade">Número de ocorrências</option>
                    <option value="data">Data-limite</option>
                  </select>
                </label>
                {termino === 'quantidade' ? (
                  <label>
                    Número de ocorrências
                    <input
                      type="number"
                      min="1"
                      step="1"
                      {...register('quantidade', {
                        validate: (v) =>
                          watch('frequencia') === 'AVULSA' ||
                          termino !== 'quantidade' ||
                          (Number.isInteger(Number(v)) && Number(v) > 0),
                      })}
                    />
                  </label>
                ) : (
                  <label>
                    Data-limite
                    <input
                      type="date"
                      {...register('fim', {
                        validate: (v) =>
                          watch('frequencia') === 'AVULSA' ||
                          termino !== 'data' ||
                          (!!v && v >= watch('data')),
                      })}
                    />
                  </label>
                )}
              </>
            )}
          </>
        )}
        <p className={estilos['ajuda']}>
          O saldo e os limites serão verificados na execução. Dias não úteis seguem o calendário
          bancário. {existente && 'Esta alteração afeta somente esta ocorrência.'}
        </p>
        {Object.keys(errors).length > 0 && (
          <p role="alert">Confira os campos obrigatórios, o valor positivo e as datas futuras.</p>
        )}
        <button type="submit">
          {ocupado ? 'Salvando…' : existente ? 'Salvar alteração' : 'Criar agendamento'}
        </button>
      </fieldset>
    </form>
  );
}
