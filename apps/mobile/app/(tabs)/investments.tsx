import { useCallback, useState } from 'react';
import {
  ActivityIndicator,
  Modal,
  Pressable,
  RefreshControl,
  SafeAreaView,
  ScrollView,
  Text,
  TextInput,
  View,
} from 'react-native';
import { useFocusEffect, useRouter } from 'expo-router';
import { StatusBar } from 'expo-status-bar';
import { Ionicons } from '@expo/vector-icons';
import {
  ApiError,
  INVESTMENT_CLASSES,
  extractDigitsToCents,
  formatCurrency,
  formatPercentPtBr,
  formatRatePtBr,
  getTodayIsoDate,
  isValidIsoDate,
  type InvestmentClass,
  type InvestmentMovementType,
  type InvestmentPortfolioSummaryResponse,
  type InvestmentResponse,
} from '@financas/shared';
import {
  AnimatedCurrencyText,
  FadeInView,
  SkeletonBlock,
} from '../../components/AnimatedUi';
import { ConfirmDialog } from '../../components/ConfirmDialog';
import { DateField } from '../../components/DateField';
import { DonutChart } from '../../components/DonutChart';
import { useResponsiveLayout } from '../../hooks/useResponsiveLayout';
import { investmentsApi } from '../../services/api';
import { emitDataChanged, useDataRefresh } from '../../services/data-events';

const MONOCHROME_SHADES = [
  '#0A0A0A',
  '#262626',
  '#404040',
  '#525252',
  '#737373',
  '#A3A3A3',
];

type ClassFilter = 'ALL' | InvestmentClass;

export default function InvestmentsScreen() {
  const router = useRouter();
  const { isDesktop } = useResponsiveLayout();

  const [classFilter, setClassFilter] = useState<ClassFilter>('ALL');
  const [selectedAllocationIdx, setSelectedAllocationIdx] = useState<number | null>(
    null
  );
  const [summary, setSummary] =
    useState<InvestmentPortfolioSummaryResponse | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [isRefreshing, setIsRefreshing] = useState(false);
  const [screenError, setScreenError] = useState<string | null>(null);

  // Create / Edit Investment modal
  const [assetModalOpen, setAssetModalOpen] = useState(false);
  const [editingAsset, setEditingAsset] = useState<InvestmentResponse | null>(null);
  const [name, setName] = useState('');
  const [ticker, setTicker] = useState('');
  const [assetClass, setAssetClass] = useState<InvestmentClass>('FIXED_INCOME');
  const [institution, setInstitution] = useState('');
  const [investedCents, setInvestedCents] = useState(0);
  const [currentCents, setCurrentCents] = useState(0);
  const [cdiPercentText, setCdiPercentText] = useState('');
  const [notes, setNotes] = useState('');
  const [assetModalError, setAssetModalError] = useState<string | null>(null);
  const [isSavingAsset, setIsSavingAsset] = useState(false);

  // Delete confirmation state
  const [deleteTarget, setDeleteTarget] = useState<InvestmentResponse | null>(null);
  const [isDeletingAsset, setIsDeletingAsset] = useState(false);

  // Movement (Aporte / Resgate) modal
  const [movementAsset, setMovementAsset] = useState<InvestmentResponse | null>(null);
  const [movementType, setMovementType] =
    useState<InvestmentMovementType>('CONTRIBUTION');
  const [movementAmountCents, setMovementAmountCents] = useState(0);
  const [movementDate, setMovementDate] = useState(getTodayIsoDate());
  const [movementNote, setMovementNote] = useState('');
  const [movementError, setMovementError] = useState<string | null>(null);
  const [isSavingMovement, setIsSavingMovement] = useState(false);

  const fetchSummary = useCallback(async (refreshing = false) => {
    if (refreshing) {
      setIsRefreshing(true);
    } else {
      setIsLoading(true);
    }
    setScreenError(null);
    try {
      const data = await investmentsApi.getSummary();
      setSummary(data);
    } catch (err) {
      setScreenError(
        err instanceof ApiError
          ? err.message
          : 'Não foi possível carregar sua carteira de investimentos.'
      );
    } finally {
      setIsLoading(false);
      setIsRefreshing(false);
    }
  }, []);

  useFocusEffect(
    useCallback(() => {
      void fetchSummary(false);
    }, [fetchSummary])
  );

  useDataRefresh(() => {
    void fetchSummary(false);
  });

  function openCreateAssetModal() {
    setEditingAsset(null);
    setName('');
    setTicker('');
    setAssetClass(classFilter === 'ALL' ? 'FIXED_INCOME' : classFilter);
    setInstitution('');
    setInvestedCents(0);
    setCurrentCents(0);
    setCdiPercentText('');
    setNotes('');
    setAssetModalError(null);
    setAssetModalOpen(true);
  }

  function openEditAssetModal(asset: InvestmentResponse) {
    const latest =
      summary?.investments.find((item) => item.id === asset.id) ?? asset;
    setEditingAsset(latest);
    setName(latest.name);
    setTicker(latest.ticker ?? '');
    setAssetClass(latest.assetClass);
    setInstitution(latest.institution ?? '');
    setInvestedCents(latest.investedAmountCents);
    setCurrentCents(latest.currentValueCents);
    setCdiPercentText(latest.cdiPercentage ? String(latest.cdiPercentage) : '');
    setNotes(latest.notes ?? '');
    setAssetModalError(null);
    setAssetModalOpen(true);
  }

  async function handleSaveAsset() {
    setAssetModalError(null);
    const trimmedName = name.trim();
    if (!trimmedName) {
      setAssetModalError('Informe o nome do investimento.');
      return;
    }
    const parsedCdi = cdiPercentText.trim()
      ? Number.parseInt(cdiPercentText.trim(), 10)
      : null;
    if (parsedCdi !== null && (Number.isNaN(parsedCdi) || parsedCdi < 1 || parsedCdi > 500)) {
      setAssetModalError('Informe um % do CDI entre 1 e 500.');
      return;
    }

    setIsSavingAsset(true);
    try {
      const effectiveCurrent =
        !editingAsset && currentCents === 0 && investedCents > 0
          ? investedCents
          : currentCents;
      const payload = {
        name: trimmedName,
        ticker: ticker.trim() || null,
        assetClass,
        institution: institution.trim() || null,
        investedAmountCents: investedCents,
        currentValueCents: effectiveCurrent,
        cdiPercentage: parsedCdi,
        notes: notes.trim() || null,
      };
      if (editingAsset) {
        await investmentsApi.update(editingAsset.id, payload);
      } else {
        await investmentsApi.create(payload);
      }
      setAssetModalOpen(false);
      await fetchSummary(false);
      emitDataChanged();
    } catch (err) {
      setAssetModalError(
        err instanceof ApiError
          ? err.message
          : 'Não foi possível salvar o investimento.'
      );
    } finally {
      setIsSavingAsset(false);
    }
  }

  async function handleConfirmDeleteAsset() {
    if (!deleteTarget) {
      return;
    }
    setIsDeletingAsset(true);
    setScreenError(null);
    try {
      await investmentsApi.delete(deleteTarget.id);
      setDeleteTarget(null);
      await fetchSummary(false);
      emitDataChanged();
    } catch (err) {
      setScreenError(
        err instanceof ApiError
          ? err.message
          : 'Não foi possível excluir o investimento.'
      );
      setDeleteTarget(null);
    } finally {
      setIsDeletingAsset(false);
    }
  }

  async function handleSaveMovement() {
    if (!movementAsset) {
      return;
    }
    setMovementError(null);
    if (movementAmountCents <= 0) {
      setMovementError('Informe um valor maior que zero.');
      return;
    }
    if (!isValidIsoDate(movementDate)) {
      setMovementError('Informe uma data válida.');
      return;
    }

    setIsSavingMovement(true);
    try {
      const updated = await investmentsApi.registerMovement(movementAsset.id, {
        type: movementType,
        amountCents: movementAmountCents,
        movementDate,
        note: movementNote.trim() || null,
      });
      setSummary((prev) =>
        prev
          ? {
              ...prev,
              investments: prev.investments.map((item) =>
                item.id === updated.id ? updated : item
              ),
            }
          : prev
      );
      await fetchSummary(false);
      setMovementAsset(null);
      emitDataChanged();
    } catch (err) {
      setMovementError(
        err instanceof ApiError
          ? err.message
          : 'Não foi possível registrar a movimentação.'
      );
    } finally {
      setIsSavingMovement(false);
    }
  }

  const totalInvestedCents = summary?.totalInvestedCents ?? 0;
  const totalCurrentValueCents = summary?.totalCurrentValueCents ?? 0;
  const totalProfitLossCents = summary?.totalProfitLossCents ?? 0;
  const totalProfitLossPercent = summary?.totalProfitLossPercent ?? null;
  const allocation = summary?.allocation ?? [];
  const rates = summary?.rates ?? null;
  const allInvestments = summary?.investments ?? [];

  const filteredInvestments =
    classFilter === 'ALL'
      ? allInvestments
      : allInvestments.filter((inv) => inv.assetClass === classFilter);

  const donutSlices = allocation.map((item, idx) => ({
    id: idx + 1,
    label: item.label,
    amountCents: item.totalValueCents,
    percentage: item.percentage,
    color: MONOCHROME_SHADES[Math.min(idx, MONOCHROME_SHADES.length - 1)],
  }));

  return (
    <SafeAreaView style={{ flex: 1, minHeight: 0 }} className="flex-1 min-h-0 bg-brand-black">
      <StatusBar style="light" />
      <View className="flex-1 min-h-0 bg-brand-black">
        <View className="px-6 pt-8 pb-6 bg-brand-black">
          <View className="flex-row items-center justify-between gap-2">
            <View className="flex-row items-center gap-3 flex-1 min-w-0">
              {!isDesktop ? (
                <Pressable
                  onPress={() => router.back()}
                  className="w-9 h-9 shrink-0 rounded-full bg-neutral-900 border border-neutral-800 items-center justify-center active:opacity-80"
                >
                  <Ionicons name="arrow-back" size={18} color="#FFFFFF" />
                </Pressable>
              ) : null}
              <View className="flex-1 min-w-0">
                <Text
                  numberOfLines={1}
                  className={
                    isDesktop
                      ? 'font-poppins-bold text-white text-2xl'
                      : 'font-poppins-bold text-white text-lg'
                  }
                >
                  Investimentos
                </Text>
                <Text
                  numberOfLines={1}
                  className="font-poppins text-neutral-400 text-xs mt-0.5"
                >
                  Patrimônio separado do saldo em conta
                </Text>
              </View>
            </View>

            <Pressable
              onPress={openCreateAssetModal}
              className="bg-white rounded-full px-3.5 py-2 shrink-0 active:opacity-80"
            >
              <Text className="font-poppins-semibold text-brand-black text-xs">
                + Novo ativo
              </Text>
            </Pressable>
          </View>

          <View className="flex-row items-center justify-between mt-5">
            <View className="flex-1 min-w-0 pr-3">
              <Text className="font-poppins text-neutral-400 text-xs">
                Patrimônio atual
              </Text>
              <AnimatedCurrencyText
                cents={totalCurrentValueCents}
                numberOfLines={1}
                adjustsFontSizeToFit
                className={
                  isDesktop
                    ? 'font-poppins-bold text-white text-2xl mt-1'
                    : 'font-poppins-bold text-white text-lg mt-1'
                }
              />
            </View>

            <View className="w-px h-10 bg-neutral-700" />

            <View className="flex-1 min-w-0 pl-3">
              <Text className="font-poppins text-neutral-400 text-xs">
                Rendimento
              </Text>
              <Text
                numberOfLines={1}
                adjustsFontSizeToFit
                className={
                  isDesktop
                    ? 'font-poppins-bold text-white text-xl mt-1'
                    : 'font-poppins-bold text-white text-base mt-1'
                }
              >
                {totalProfitLossCents > 0 ? '+ ' : ''}
                {formatCurrency(totalProfitLossCents)}
              </Text>
              {totalProfitLossPercent !== null ? (
                <Text className="font-poppins-medium text-neutral-300 text-xs mt-0.5">
                  {formatPercentPtBr(totalProfitLossPercent, {
                    signed: true,
                    decimals: 2,
                  })}
                </Text>
              ) : null}
            </View>
          </View>

          <View className="mt-4 pt-3 border-t border-neutral-800 flex-row items-center justify-between flex-wrap gap-2">
            <Text className="font-poppins text-neutral-400 text-xs">
              Total aportado: {formatCurrency(totalInvestedCents)}
            </Text>
            {rates && (rates.selicAnnualPercent || rates.cdiAnnualPercent) ? (
              <View className="bg-neutral-900 border border-neutral-800 rounded-full px-3 py-1">
                <Text className="font-poppins-medium text-neutral-300 text-[11px]">
                  {rates.selicAnnualPercent
                    ? `Selic ${formatRatePtBr(rates.selicAnnualPercent)}%`
                    : ''}
                  {rates.selicAnnualPercent && rates.cdiAnnualPercent ? ' · ' : ''}
                  {rates.cdiAnnualPercent
                    ? `CDI ${formatRatePtBr(rates.cdiAnnualPercent)}% a.a.`
                    : ''}
                  {rates.referenceDate ? ` · BCB ${rates.referenceDate}` : ''}
                </Text>
              </View>
            ) : null}
          </View>
        </View>

        <View className="flex-1 min-h-0 bg-brand-surface rounded-t-[32px] px-6 pt-6 overflow-hidden">
          <ScrollView
            style={{ flex: 1, minHeight: 0 }}
            className="flex-1 min-h-0"
            showsVerticalScrollIndicator={false}
            contentContainerStyle={{
              paddingBottom: isDesktop ? 40 : 100,
              maxWidth: isDesktop ? 1120 : undefined,
              width: '100%',
              alignSelf: 'center',
            }}
            refreshControl={
              <RefreshControl
                refreshing={isRefreshing}
                onRefresh={() => void fetchSummary(true)}
                tintColor="#0A0A0A"
              />
            }
          >
            {screenError ? (
              <View className="mb-4 rounded-2xl bg-red-50 border border-red-200 px-4 py-3">
                <Text className="font-poppins-medium text-red-600 text-xs">
                  {screenError}
                </Text>
              </View>
            ) : null}

            {isLoading && !summary ? (
              <View className="gap-4">
                <SkeletonBlock height={200} />
                <SkeletonBlock height={120} />
              </View>
            ) : allInvestments.length === 0 ? (
              <View className="bg-brand-card rounded-2xl p-6 border border-brand-border items-center">
                <Text className="font-poppins-semibold text-brand-black text-base">
                  Nenhum investimento cadastrado
                </Text>
                <Text className="font-poppins text-brand-muted text-xs text-center mt-1 mb-5">
                  Cadastre seus ativos de Renda Fixa, Reserva, Ações, FIIs ou
                  Cripto para acompanhar alocação e rentabilidade.
                </Text>
                <Pressable
                  onPress={openCreateAssetModal}
                  className="bg-brand-black rounded-full px-6 py-3 active:opacity-80"
                >
                  <Text className="font-poppins-semibold text-white text-sm">
                    Cadastrar primeiro ativo
                  </Text>
                </Pressable>
              </View>
            ) : (
              <FadeInView
                style={
                  isDesktop
                    ? { flexDirection: 'row', gap: 24, alignItems: 'flex-start' }
                    : undefined
                }
              >
                {/* Allocation Donut Card */}
                {donutSlices.length > 0 ? (
                  <View
                    style={isDesktop ? { flex: 0.9 } : undefined}
                    className="bg-brand-card rounded-2xl p-5 border border-brand-border mb-6"
                  >
                    <Text className="font-poppins-semibold text-brand-black text-sm mb-4">
                      Alocação por classe
                    </Text>
                    <DonutChart
                      slices={donutSlices}
                      totalCents={totalCurrentValueCents}
                      isExpense={false}
                      selectedId={selectedAllocationIdx}
                      onSelect={setSelectedAllocationIdx}
                    />
                  </View>
                ) : null}

                {/* Assets list */}
                <View style={isDesktop ? { flex: 1.2 } : undefined}>
                  {isDesktop ? (
                    <View className="flex-row flex-wrap gap-2 mb-4">
                      <Pressable
                        onPress={() => setClassFilter('ALL')}
                        className={
                          classFilter === 'ALL'
                            ? 'bg-brand-black rounded-full px-4 py-2'
                            : 'bg-white border border-brand-border rounded-full px-4 py-2'
                        }
                      >
                        <Text
                          className={
                            classFilter === 'ALL'
                              ? 'font-poppins-semibold text-white text-xs'
                              : 'font-poppins text-brand-black text-xs'
                          }
                        >
                          Todos ({allInvestments.length})
                        </Text>
                      </Pressable>
                      {INVESTMENT_CLASSES.map((cls) => {
                        const active = classFilter === cls.value;
                        return (
                          <Pressable
                            key={cls.value}
                            onPress={() => setClassFilter(cls.value)}
                            className={
                              active
                                ? 'bg-brand-black rounded-full px-4 py-2'
                                : 'bg-white border border-brand-border rounded-full px-4 py-2'
                            }
                          >
                            <Text
                              className={
                                active
                                  ? 'font-poppins-semibold text-white text-xs'
                                  : 'font-poppins text-brand-black text-xs'
                              }
                            >
                              {cls.label}
                            </Text>
                          </Pressable>
                        );
                      })}
                    </View>
                  ) : (
                    <ScrollView
                      horizontal
                      showsHorizontalScrollIndicator={false}
                      className="mb-4"
                      contentContainerStyle={{ gap: 8 }}
                    >
                      <Pressable
                        onPress={() => setClassFilter('ALL')}
                        className={
                          classFilter === 'ALL'
                            ? 'bg-brand-black rounded-full px-4 py-2'
                            : 'bg-white border border-brand-border rounded-full px-4 py-2'
                        }
                      >
                        <Text
                          className={
                            classFilter === 'ALL'
                              ? 'font-poppins-semibold text-white text-xs'
                              : 'font-poppins text-brand-black text-xs'
                          }
                        >
                          Todos ({allInvestments.length})
                        </Text>
                      </Pressable>
                      {INVESTMENT_CLASSES.map((cls) => {
                        const active = classFilter === cls.value;
                        return (
                          <Pressable
                            key={cls.value}
                            onPress={() => setClassFilter(cls.value)}
                            className={
                              active
                                ? 'bg-brand-black rounded-full px-4 py-2'
                                : 'bg-white border border-brand-border rounded-full px-4 py-2'
                            }
                          >
                            <Text
                              className={
                                active
                                  ? 'font-poppins-semibold text-white text-xs'
                                  : 'font-poppins text-brand-black text-xs'
                              }
                            >
                              {cls.label}
                            </Text>
                          </Pressable>
                        );
                      })}
                    </ScrollView>
                  )}

                  <View className="gap-3">
                    {filteredInvestments.map((inv) => (
                      <View
                        key={inv.id}
                        className="bg-brand-card rounded-2xl p-5 border border-brand-border"
                      >
                        <View className="flex-row items-start justify-between">
                          <View className="flex-1 pr-3">
                            <View className="flex-row items-center gap-2 flex-wrap mb-1">
                              <View className="bg-brand-surface border border-brand-border rounded-full px-2.5 py-0.5">
                                <Text className="font-poppins-medium text-brand-black text-[10px]">
                                  {inv.assetClassLabel}
                                </Text>
                              </View>
                              {inv.ticker ? (
                                <View className="bg-brand-black rounded-full px-2.5 py-0.5">
                                  <Text className="font-poppins-semibold text-white text-[10px]">
                                    {inv.ticker}
                                  </Text>
                                </View>
                              ) : null}
                              {inv.cdiPercentage ? (
                                <Text className="font-poppins text-brand-muted text-[10px]">
                                  {inv.cdiPercentage}% CDI
                                </Text>
                              ) : null}
                            </View>

                            <Text className="font-poppins-semibold text-brand-black text-base">
                              {inv.name}
                            </Text>
                            {inv.institution ? (
                              <Text className="font-poppins text-brand-muted text-xs mt-0.5">
                                {inv.institution}
                              </Text>
                            ) : null}
                          </View>

                          <View className="flex-row gap-1.5">
                            <Pressable
                              onPress={() => openEditAssetModal(inv)}
                              className="w-8 h-8 rounded-full bg-brand-surface border border-brand-border items-center justify-center active:opacity-80"
                            >
                              <Ionicons
                                name="pencil-outline"
                                size={14}
                                color="#0A0A0A"
                              />
                            </Pressable>
                            <Pressable
                              onPress={() => setDeleteTarget(inv)}
                              className="w-8 h-8 rounded-full bg-brand-surface border border-brand-border items-center justify-center active:opacity-80"
                            >
                              <Ionicons
                                name="trash-outline"
                                size={14}
                                color="#0A0A0A"
                              />
                            </Pressable>
                          </View>
                        </View>

                        <View className="flex-row items-end justify-between mt-4 pt-3 border-t border-brand-border">
                          <View>
                            <Text className="font-poppins text-brand-muted text-[11px]">
                              Valor atual
                            </Text>
                            <Text className="font-poppins-bold text-brand-black text-lg mt-0.5">
                              {formatCurrency(inv.currentValueCents)}
                            </Text>
                            <Text className="font-poppins text-brand-muted text-[11px]">
                              Aportado: {formatCurrency(inv.investedAmountCents)}
                            </Text>
                          </View>

                          <View className="items-end">
                            <Text className="font-poppins text-brand-muted text-[11px]">
                              Resultado
                            </Text>
                            <Text className="font-poppins-semibold text-brand-black text-sm mt-0.5">
                              {inv.profitLossCents > 0 ? '+ ' : ''}
                              {formatCurrency(inv.profitLossCents)}
                              {inv.profitLossPercent !== null
                                ? ` (${formatPercentPtBr(inv.profitLossPercent, { signed: true, decimals: 2 })})`
                                : ''}
                            </Text>
                          </View>
                        </View>

                        <Pressable
                          onPress={() => {
                            setMovementAsset(inv);
                            setMovementType('CONTRIBUTION');
                            setMovementAmountCents(0);
                            setMovementDate(getTodayIsoDate());
                            setMovementNote('');
                            setMovementError(null);
                          }}
                          className="mt-4 bg-brand-black rounded-full py-2.5 items-center active:opacity-80"
                        >
                          <Text className="font-poppins-semibold text-white text-xs">
                            + Aporte / Resgate
                          </Text>
                        </Pressable>
                      </View>
                    ))}
                  </View>
                </View>
              </FadeInView>
            )}
          </ScrollView>
        </View>
      </View>

      {/* Modal Criar / Editar Ativo */}
      <Modal
        visible={assetModalOpen}
        transparent
        animationType="fade"
        onRequestClose={() => {
          if (!isSavingAsset) {
            setAssetModalOpen(false);
          }
        }}
      >
        <View className="flex-1 bg-black/50 justify-center px-6">
          <ScrollView
            contentContainerStyle={{ flexGrow: 1, justifyContent: 'center' }}
            keyboardShouldPersistTaps="handled"
          >
            <View className="bg-white rounded-3xl p-6 w-full max-w-md self-center">
              <Text className="font-poppins-semibold text-brand-black text-lg mb-4">
                {editingAsset ? 'Editar investimento' : 'Novo investimento'}
              </Text>

              {assetModalError ? (
                <View className="mb-3 rounded-xl bg-red-50 border border-red-200 px-3 py-2">
                  <Text className="font-poppins-medium text-red-600 text-xs">
                    {assetModalError}
                  </Text>
                </View>
              ) : null}

              <View className="gap-3">
                <View>
                  <Text className="font-poppins-medium text-brand-black text-xs mb-1">
                    Nome do ativo
                  </Text>
                  <TextInput
                    value={name}
                    onChangeText={setName}
                    onSubmitEditing={() => void handleSaveAsset()}
                    returnKeyType="done"
                    placeholder="Ex.: Tesouro Selic, CDB 100% CDI, MXRF11..."
                    placeholderTextColor="#9CA3AF"
                    className="bg-brand-surface border border-brand-border rounded-2xl px-4 py-3 font-poppins text-brand-black text-sm"
                  />
                </View>

                <View>
                  <Text className="font-poppins-medium text-brand-black text-xs mb-1.5">
                    Classe do ativo
                  </Text>
                  <View className="flex-row flex-wrap gap-2">
                    {INVESTMENT_CLASSES.map((cls) => {
                      const selected = assetClass === cls.value;
                      return (
                        <Pressable
                          key={cls.value}
                          onPress={() => setAssetClass(cls.value)}
                          className={
                            selected
                              ? 'rounded-full px-3.5 py-1.5 bg-brand-black border border-brand-black'
                              : 'rounded-full px-3.5 py-1.5 bg-brand-surface border border-brand-border'
                          }
                        >
                          <Text
                            className={
                              selected
                                ? 'font-poppins-medium text-white text-xs'
                                : 'font-poppins text-brand-black text-xs'
                            }
                          >
                            {cls.label}
                          </Text>
                        </Pressable>
                      );
                    })}
                  </View>
                </View>

                <View className="flex-row gap-3">
                  <View className="flex-1">
                    <Text className="font-poppins-medium text-brand-black text-xs mb-1">
                      Ticker (opcional)
                    </Text>
                    <TextInput
                      value={ticker}
                      onChangeText={setTicker}
                      autoCapitalize="characters"
                      placeholder="Ex.: PETR4"
                      placeholderTextColor="#9CA3AF"
                      className="bg-brand-surface border border-brand-border rounded-2xl px-4 py-3 font-poppins text-brand-black text-sm"
                    />
                  </View>
                  <View className="flex-1">
                    <Text className="font-poppins-medium text-brand-black text-xs mb-1">
                      Instituição
                    </Text>
                    <TextInput
                      value={institution}
                      onChangeText={setInstitution}
                      placeholder="Ex.: Nubank, XP"
                      placeholderTextColor="#9CA3AF"
                      className="bg-brand-surface border border-brand-border rounded-2xl px-4 py-3 font-poppins text-brand-black text-sm"
                    />
                  </View>
                </View>

                <View className="flex-row gap-3">
                  <View className="flex-1">
                    <Text className="font-poppins-medium text-brand-black text-xs mb-1">
                      Total aportado
                    </Text>
                    <TextInput
                      value={formatCurrency(investedCents)}
                      onChangeText={(txt) =>
                        setInvestedCents(extractDigitsToCents(txt))
                      }
                      editable={!editingAsset || editingAsset.movementCount === 0}
                      keyboardType="number-pad"
                      className={
                        editingAsset && editingAsset.movementCount > 0
                          ? 'bg-neutral-100 border border-brand-border rounded-2xl px-4 py-3 font-poppins-semibold text-brand-muted text-sm'
                          : 'bg-brand-surface border border-brand-border rounded-2xl px-4 py-3 font-poppins-semibold text-brand-black text-sm'
                      }
                    />
                    {editingAsset && editingAsset.movementCount > 0 ? (
                      <Text className="font-poppins text-brand-muted text-[10px] mt-1">
                        Atualizado via aportes e resgates
                      </Text>
                    ) : null}
                  </View>

                  <View className="flex-1">
                    <Text className="font-poppins-medium text-brand-black text-xs mb-1">
                      Valor atual
                    </Text>
                    <TextInput
                      value={formatCurrency(currentCents)}
                      onChangeText={(txt) =>
                        setCurrentCents(extractDigitsToCents(txt))
                      }
                      keyboardType="number-pad"
                      className="bg-brand-surface border border-brand-border rounded-2xl px-4 py-3 font-poppins-semibold text-brand-black text-sm"
                    />
                  </View>
                </View>

                {assetClass === 'FIXED_INCOME' || assetClass === 'RESERVE' ? (
                  <View>
                    <Text className="font-poppins-medium text-brand-black text-xs mb-1">
                      % do CDI (opcional)
                    </Text>
                    <TextInput
                      value={cdiPercentText}
                      onChangeText={(txt) =>
                        setCdiPercentText(txt.replace(/\D/g, '').slice(0, 3))
                      }
                      keyboardType="number-pad"
                      placeholder="Ex.: 100"
                      placeholderTextColor="#9CA3AF"
                      className="bg-brand-surface border border-brand-border rounded-2xl px-4 py-3 font-poppins text-brand-black text-sm"
                    />
                  </View>
                ) : null}
              </View>

              <View className="flex-row gap-3 mt-6">
                <Pressable
                  onPress={() => setAssetModalOpen(false)}
                  disabled={isSavingAsset}
                  className="flex-1 bg-brand-surface border border-brand-border rounded-full py-3 items-center"
                >
                  <Text className="font-poppins-medium text-brand-black text-sm">
                    Cancelar
                  </Text>
                </Pressable>
                <Pressable
                  onPress={() => void handleSaveAsset()}
                  disabled={isSavingAsset}
                  className="flex-1 bg-brand-black rounded-full py-3 items-center"
                >
                  {isSavingAsset ? (
                    <ActivityIndicator color="#FFFFFF" />
                  ) : (
                    <Text className="font-poppins-semibold text-white text-sm">
                      Salvar
                    </Text>
                  )}
                </Pressable>
              </View>
            </View>
          </ScrollView>
        </View>
      </Modal>

      {/* Modal Aporte / Resgate */}
      <Modal
        visible={movementAsset !== null}
        transparent
        animationType="fade"
        onRequestClose={() => {
          if (!isSavingMovement) {
            setMovementAsset(null);
          }
        }}
      >
        <View className="flex-1 bg-black/50 justify-center px-6">
          <View className="bg-white rounded-3xl p-6 w-full max-w-md self-center">
            <Text className="font-poppins-semibold text-brand-black text-lg mb-1">
              Movimentar ativo
            </Text>
            <Text className="font-poppins text-brand-muted text-xs mb-4">
              {movementAsset?.name}
            </Text>

            {movementError ? (
              <Text className="font-poppins text-brand-black text-xs mb-3">
                {movementError}
              </Text>
            ) : null}

            <View className="flex-row bg-brand-surface border border-brand-border rounded-full p-1 mb-4">
              <Pressable
                onPress={() => setMovementType('CONTRIBUTION')}
                className={
                  movementType === 'CONTRIBUTION'
                    ? 'flex-1 bg-brand-black rounded-full py-2 items-center'
                    : 'flex-1 rounded-full py-2 items-center'
                }
              >
                <Text
                  className={
                    movementType === 'CONTRIBUTION'
                      ? 'font-poppins-semibold text-white text-xs'
                      : 'font-poppins text-brand-muted text-xs'
                  }
                >
                  + Aporte
                </Text>
              </Pressable>
              <Pressable
                onPress={() => setMovementType('REDEMPTION')}
                className={
                  movementType === 'REDEMPTION'
                    ? 'flex-1 bg-brand-black rounded-full py-2 items-center'
                    : 'flex-1 rounded-full py-2 items-center'
                }
              >
                <Text
                  className={
                    movementType === 'REDEMPTION'
                      ? 'font-poppins-semibold text-white text-xs'
                      : 'font-poppins text-brand-muted text-xs'
                  }
                >
                  - Resgate
                </Text>
              </Pressable>
            </View>

            <View className="gap-3 mb-5">
              <View>
                <Text className="font-poppins-medium text-brand-black text-xs mb-1">
                  Valor
                </Text>
                <TextInput
                  value={formatCurrency(movementAmountCents)}
                  onChangeText={(txt) =>
                    setMovementAmountCents(extractDigitsToCents(txt))
                  }
                  keyboardType="number-pad"
                  className="bg-brand-surface border border-brand-border rounded-2xl px-4 py-3 font-poppins-bold text-brand-black text-xl"
                />
              </View>

              <View>
                <Text className="font-poppins-medium text-brand-black text-xs mb-1">
                  Data
                </Text>
                <DateField
                  value={movementDate}
                  onChange={setMovementDate}
                  disabled={isSavingMovement}
                />
              </View>
            </View>

            <View className="flex-row gap-3">
              <Pressable
                onPress={() => setMovementAsset(null)}
                disabled={isSavingMovement}
                className="flex-1 bg-brand-surface border border-brand-border rounded-full py-3 items-center"
              >
                <Text className="font-poppins-medium text-brand-black text-sm">
                  Cancelar
                </Text>
              </Pressable>
              <Pressable
                onPress={() => void handleSaveMovement()}
                disabled={isSavingMovement}
                className="flex-1 bg-brand-black rounded-full py-3 items-center"
              >
                {isSavingMovement ? (
                  <ActivityIndicator color="#FFFFFF" />
                ) : (
                  <Text className="font-poppins-semibold text-white text-sm">
                    Confirmar
                  </Text>
                )}
              </Pressable>
            </View>
          </View>
        </View>
      </Modal>
      <ConfirmDialog
        visible={deleteTarget !== null}
        title="Excluir investimento?"
        message={
          deleteTarget
            ? `Tem certeza que deseja excluir "${deleteTarget.name}" e todo o histórico de aportes/resgates deste ativo?`
            : ''
        }
        confirmLabel="Excluir"
        isLoading={isDeletingAsset}
        onConfirm={() => void handleConfirmDeleteAsset()}
        onCancel={() => setDeleteTarget(null)}
      />
    </SafeAreaView>
  );
}
