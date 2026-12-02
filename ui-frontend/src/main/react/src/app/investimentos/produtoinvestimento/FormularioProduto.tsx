import { useForm } from 'react-hook-form';
import { normalizarValor } from '../../operacoesbancarias/transferencia/transferencia.api';
import estilos from '../investimento.module.css';
import type { Liquidez, Produto, TipoAtivo, TipoRentabilidade } from './produto.api';
import { nomesRentabilidade, nomesTipoAtivo } from './produto.api';

interface Campos {
  nome: string;
  tipoAtivo: TipoAtivo;
  tipoRentabilidade: TipoRentabilidade;
  taxa: string;
  liquidez: Liquidez;
  carenciaDias: string;
  aplicacaoMinima: string;
  codigoNegociacao: string;
  disponivel: boolean;
}
interface Props {
  existente?: Produto;
  ocupado: boolean;
  enviar: (produto: Produto) => void;
}
const TAXA = /^[0-9]{1,4}([.,][0-9]{1,4})?$/;

export function FormularioProduto({ existente, ocupado, enviar }: Props) {
  const {
    register,
    watch,
    handleSubmit,
    formState: { errors },
  } = useForm<Campos>({
    shouldUnregister: true,
    defaultValues: {
      nome: existente?.nome ?? '',
      tipoAtivo: existente?.tipoAtivo ?? 'CDB',
      tipoRentabilidade: existente?.rentabilidade?.tipo ?? 'PREFIXADO',
      taxa: existente?.rentabilidade?.taxa ?? '',
      liquidez: existente?.liquidez ?? 'DIARIA',
      carenciaDias: String(existente?.carenciaDias ?? 0),
      aplicacaoMinima: existente?.aplicacaoMinima.valor ?? '',
      codigoNegociacao: existente?.codigoNegociacao ?? '',
      disponivel: existente?.disponivel ?? true,
    },
  });
  const tipoAtivo = watch('tipoAtivo');
  const liquidez = watch('liquidez');
  const acao = tipoAtivo === 'ACAO';
  return (
    <form
      className={estilos['cartao']}
      noValidate
      onSubmit={handleSubmit((d) =>
        enviar({
          nome: d.nome.trim(),
          tipoAtivo: d.tipoAtivo,
          rentabilidade: acao
            ? null
            : {
                tipo: d.tipoAtivo === 'FUNDO' ? 'POS_FIXADO_CDI' : d.tipoRentabilidade,
                taxa: d.taxa.trim().replace(',', '.'),
              },
          liquidez: acao ? 'DIARIA' : d.liquidez,
          carenciaDias: !acao && d.liquidez === 'CARENCIA' ? Number(d.carenciaDias) : 0,
          aplicacaoMinima: {
            valor: normalizarValor(d.aplicacaoMinima) ?? d.aplicacaoMinima,
            moeda: 'BRL',
          },
          codigoNegociacao: acao ? d.codigoNegociacao.trim().toUpperCase() : null,
          disponivel: d.disponivel,
        }),
      )}
    >
      <fieldset className={estilos['campos']} disabled={ocupado}>
        <label>
          Nome
          <input {...register('nome', { validate: (v) => !!v.trim(), maxLength: 100 })} />
          {errors.nome && <span className={estilos['erroCampo']}>Informe o nome.</span>}
        </label>
        <label>
          Tipo de ativo
          <select {...register('tipoAtivo')}>
            {(Object.keys(nomesTipoAtivo) as TipoAtivo[]).map((t) => (
              <option key={t} value={t}>
                {nomesTipoAtivo[t]}
              </option>
            ))}
          </select>
        </label>
        {acao ? (
          <label>
            Código de negociação
            <input
              {...register('codigoNegociacao', {
                validate: (v) => /^[A-Za-z]{4}[0-9]{1,2}$/.test(v.trim()),
              })}
            />
            {errors.codigoNegociacao && (
              <span className={estilos['erroCampo']}>Use o formato PETR4.</span>
            )}
          </label>
        ) : (
          <>
            {tipoAtivo === 'CDB' && (
              <label>
                Rentabilidade
                <select {...register('tipoRentabilidade')}>
                  {(Object.keys(nomesRentabilidade) as TipoRentabilidade[]).map((t) => (
                    <option key={t} value={t}>
                      {nomesRentabilidade[t]}
                    </option>
                  ))}
                </select>
              </label>
            )}
            <label>
              Taxa (%)
              <input inputMode="decimal" {...register('taxa', { pattern: TAXA, required: true })} />
              {errors.taxa && (
                <span className={estilos['erroCampo']}>Use até quatro casas decimais.</span>
              )}
            </label>
            <label>
              Liquidez
              <select {...register('liquidez')}>
                <option value="DIARIA">Diária</option>
                <option value="CARENCIA">Com carência</option>
              </select>
            </label>
            {liquidez === 'CARENCIA' && (
              <label>
                Carência (dias)
                <input
                  inputMode="numeric"
                  {...register('carenciaDias', { validate: (v) => /^[1-9][0-9]{0,4}$/.test(v) })}
                />
                {errors.carenciaDias && (
                  <span className={estilos['erroCampo']}>Informe um número de dias positivo.</span>
                )}
              </label>
            )}
          </>
        )}
        <label>
          Aplicação mínima (R$)
          <input
            inputMode="decimal"
            {...register('aplicacaoMinima', {
              validate: (v) => {
                const n = normalizarValor(v);
                return !!n && !/^0+\.00$/.test(n);
              },
            })}
          />
          {errors.aplicacaoMinima && (
            <span className={estilos['erroCampo']}>Informe um valor positivo.</span>
          )}
        </label>
        <label className={estilos['marcacao']}>
          <input type="checkbox" {...register('disponivel')} />
          Disponível para aplicação
        </label>
      </fieldset>
      <div className={estilos['acoes']}>
        <button type="submit" disabled={ocupado}>
          Salvar
        </button>
      </div>
    </form>
  );
}
