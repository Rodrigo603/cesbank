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
  tipoChave: string;
  instituicao: string;
  agencia: string;
  numeroConta: string;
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
  const destinoAnterior = existente?.destino ?? '';
  const pixAnterior = /^f2:pix:([^:]+):(.+)$/.exec(destinoAnterior);
  const contaAnterior = /^f2:conta:([^:]+):([^:]+):([^:]+)$/.exec(destinoAnterior);
  const {
    register,
    handleSubmit,
    watch,
    formState: { errors },
  } = useForm<Campos>({
    defaultValues: {
      conta: '',
      tipo: existente?.tipo ?? 'PIX',
      destino: pixAnterior?.[2] ?? (existente?.tipo === 'TRANSFERENCIA' ? '' : destinoAnterior),
      tipoChave: pixAnterior?.[1] ?? 'EMAIL',
      instituicao: contaAnterior?.[1] ?? '',
      agencia: contaAnterior?.[2] ?? '',
      numeroConta: contaAnterior?.[3] ?? '',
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
  return (
    <form
      className={estilos['cartao']}
      onSubmit={handleSubmit((d) => {
        let destino = d.destino.trim();
        if (d.tipo === 'PIX') {
          const pixLegadoInalterado =
            existente?.tipo === 'PIX' && !pixAnterior && destino === destinoAnterior &&
            d.tipoChave === 'EMAIL' && !destino.includes('@');
          if (!pixLegadoInalterado) destino = `f2:pix:${d.tipoChave}:${destino}`;
        } else if (d.tipo === 'TRANSFERENCIA') {
          destino = `f2:conta:${d.instituicao}:${d.agencia}:${d.numeroConta}`;
        }
        const pagamento: Pagamento = {
          tipo: d.tipo,
          destino,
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
        {tipo === 'PIX' && (
          <label>
            Tipo de chave Pix
            <select {...register('tipoChave')}>
              <option value="EMAIL">E-mail</option>
              <option value="CPF">CPF</option>
              <option value="CNPJ">CNPJ</option>
              <option value="PHONE">Telefone com código do país</option>
              <option value="EVP">Chave aleatória</option>
            </select>
          </label>
        )}
        {tipo === 'TRANSFERENCIA' ? (
          <>
            <label>
              Instituição (ISPB)
              <input inputMode="numeric" {...register('instituicao', {
                validate: (v) => watch('tipo') !== 'TRANSFERENCIA' || /^[0-9]{8}$/.test(v),
              })} />
            </label>
            <label>
              Agência de destino
              <input inputMode="numeric" {...register('agencia', {
                validate: (v) => watch('tipo') !== 'TRANSFERENCIA' || /^[0-9]{1,4}$/.test(v),
              })} />
            </label>
            <label>
              Número da conta de destino
              <input inputMode="numeric" {...register('numeroConta', {
                validate: (v) => watch('tipo') !== 'TRANSFERENCIA' || /^[0-9]{1,20}$/.test(v),
              })} />
            </label>
          </>
        ) : (
          <label>
            {tipo === 'PIX' ? 'Chave Pix do destinatário' : 'Linha digitável ou código do boleto'}
            <input {...register('destino', {
              validate: (v) => watch('tipo') === 'TRANSFERENCIA' || (!!v.trim() && v.length <= 480),
            })} />
          </label>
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
