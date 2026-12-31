import { useCallback, useState } from 'react';
import {
  ActivityIndicator,
  Pressable,
  RefreshControl,
  SafeAreaView,
  ScrollView,
  Text,
  View,
} from 'react-native';
import { useFocusEffect } from 'expo-router';
import { StatusBar } from 'expo-status-bar';
import { Ionicons } from '@expo/vector-icons';
import {
  ApiError,
  formatCurrency,
  formatMonthYearPtBr,
  type AnalyticsPeriod,
  type BalanceAnalyticsResponse,
  type CategoryAnalyticsResponse,
  type TransactionType,
} from '@financas/shared';
import {
  AnimatedCurrencyText,
  AnimatedProgressBar,
  AnimatedVerticalBar,
  FadeInView,
  SkeletonBlock,
} from '../../components/AnimatedUi';
import { DonutChart } from '../../components/DonutChart';
import { useResponsiveLayout } from '../../hooks/useResponsiveLayout';
import { analyticsApi } from '../../services/api';
import { useDataRefresh } from '../../services/data-events';

const BAR_MAX_HEIGHT = 128;
const MONOCHROME_SHADES = [
  '#0A0A0A',
  '#262626',
  '#404040',
  '#525252',
  '#737373',
  '#8C8C8C',
];

function computeBarHeight(valueCents: number, maxCents: number): number {
  if (valueCents <= 0 || maxCents <= 0) {
    return 4;
  }
  const scaled = Math.round((valueCents / maxCents) * BAR_MAX_HEIGHT);
  return Math.max(6, Math.min(BAR_MAX_HEIGHT, scaled));
}

export default function AnalyticsScreen() {
  const { isDesktop } = useResponsiveLayout();
  const now = new Date();
  const [period, setPeriod] = useState<AnalyticsPeriod>('MONTH');
  const [year, setYear] = useState(now.getFullYear());
  const [month, setMonth] = useState(now.getMonth() + 1);
  const [categoryType, setCategoryType] = useState<TransactionType>('EXPENSE');
  const [selectedBucketIndex, setSelectedBucketIndex] = useState<number | null>(
    null
  );
  const [selectedCategoryId, setSelectedCategoryId] = useState<number | null>(
    null
  );

  const [balance, setBalance] = useState<BalanceAnalyticsResponse | null>(null);
  const [categoryData, setCategoryData] =
    useState<CategoryAnalyticsResponse | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [isRefreshing, setIsRefreshing] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const fetchAnalytics = useCallback(
    async (refreshing = false) => {
      if (refreshing) {
        setIsRefreshing(true);
      } else {
        setIsLoading(true);
      }
      setError(null);
      try {
        const baseParams = {
          period,
          year,
          month: period === 'MONTH' ? month : undefined,
        };
        const [balanceRes, categoryRes] = await Promise.all([
          analyticsApi.getBalance(baseParams),
          analyticsApi.getByCategory({ ...baseParams, type: categoryType }),
        ]);
        setBalance(balanceRes);
        setCategoryData(categoryRes);
      } catch (err) {
        setError(
          err instanceof ApiError
            ? err.message
            : 'Não foi possível carregar as análises.'
        );
      } finally {
        setIsLoading(false);
        setIsRefreshing(false);
      }
    },
    [period, year, month, categoryType]
  );

  useFocusEffect(
    useCallback(() => {
      void fetchAnalytics(false);
    }, [fetchAnalytics])
  );

  useDataRefresh(() => {
    void fetchAnalytics(false);
  });

  function handleChangePeriod(next: AnalyticsPeriod) {
    setPeriod(next);
    setSelectedBucketIndex(null);
    setSelectedCategoryId(null);
  }

  function handlePreviousPeriod() {
    setSelectedBucketIndex(null);
    setSelectedCategoryId(null);
    if (period === 'YEAR') {
      setYear((prev) => prev - 1);
      return;
    }
    if (month === 1) {
      setMonth(12);
      setYear((prev) => prev - 1);
    } else {
      setMonth((prev) => prev - 1);
    }
  }

  function handleNextPeriod() {
    setSelectedBucketIndex(null);
    setSelectedCategoryId(null);
    if (period === 'YEAR') {
      setYear((prev) => prev + 1);
      return;
    }
    if (month === 12) {
      setMonth(1);
      setYear((prev) => prev + 1);
    } else {
      setMonth((prev) => prev + 1);
    }
  }

  const totalIncomeCents = balance?.totalIncomeCents ?? 0;
  const totalExpenseCents = balance?.totalExpenseCents ?? 0;
  const netBalanceCents = balance?.netBalanceCents ?? 0;
  const buckets = balance?.buckets ?? [];

  const maxBucketCents = buckets.reduce(
    (max, item) => Math.max(max, item.incomeCents, item.expenseCents),
    0
  );

  const selectedBucket =
    selectedBucketIndex !== null && buckets[selectedBucketIndex]
      ? buckets[selectedBucketIndex]
      : null;

  const categories = categoryData?.categories ?? [];
  const totalCategoryCents = categoryData?.totalAmountCents ?? 0;
  const previousTotalCategoryCents = categoryData?.previousTotalAmountCents ?? 0;
  const deltaCategoryCents = categoryData?.deltaAmountCents ?? 0;
  const deltaCategoryPercent = categoryData?.deltaPercentage ?? null;
  const categoryChanges = categoryData?.categoryChanges ?? [];

  const donutSlices = categories.map((cat, idx) => ({
    id: cat.categoryId,
    label: cat.categoryName,
    amountCents: cat.amountCents,
    percentage: cat.percentage,
    color: MONOCHROME_SHADES[Math.min(idx, MONOCHROME_SHADES.length - 1)],
  }));

  const previousPeriodLabel =
    period === 'MONTH' ? 'mês anterior' : 'ano anterior';
  const comparisonVerb = categoryType === 'EXPENSE' ? 'gasto' : 'recebido';

  return (
    <SafeAreaView style={{ flex: 1, minHeight: 0 }} className="flex-1 min-h-0 bg-brand-black">
      <StatusBar style="light" />
      <View className="flex-1 min-h-0 bg-brand-black">
        <View className="px-6 pt-8 pb-6 bg-brand-black">
          <Text className="font-poppins-bold text-white text-2xl">
            Análises
          </Text>
          <Text className="font-poppins text-neutral-400 text-xs mt-0.5">
            {period === 'MONTH'
              ? formatMonthYearPtBr(year, month)
              : `Ano ${year}`}
          </Text>

          <View className="flex-row items-center justify-between mt-5">
            <View className="flex-1 pr-4">
              <Text className="font-poppins text-neutral-400 text-xs">
                Receitas
              </Text>
              <AnimatedCurrencyText
                cents={totalIncomeCents}
                numberOfLines={1}
                adjustsFontSizeToFit
                className="font-poppins-bold text-white text-xl mt-1"
              />
            </View>

            <View className="w-px h-10 bg-neutral-700" />

            <View className="flex-1 pl-4">
              <Text className="font-poppins text-neutral-400 text-xs">
                Despesas
              </Text>
              <AnimatedCurrencyText
                cents={totalExpenseCents > 0 ? -totalExpenseCents : 0}
                numberOfLines={1}
                adjustsFontSizeToFit
                className="font-poppins-bold text-white text-xl mt-1"
              />
            </View>
          </View>

          <View className="mt-4 pt-3 border-t border-neutral-800 flex-row items-center justify-between">
            <Text className="font-poppins text-neutral-400 text-xs">
              Balanço do período
            </Text>
            <AnimatedCurrencyText
              cents={netBalanceCents}
              className="font-poppins-semibold text-white text-sm"
            />
          </View>
        </View>

        <View className="flex-1 min-h-0 bg-brand-surface rounded-t-[32px] px-6 pt-6 overflow-hidden">
          <ScrollView
            style={{ flex: 1, minHeight: 0 }}
            className="flex-1 min-h-0"
            showsVerticalScrollIndicator={false}
            contentContainerStyle={{
              paddingBottom: isDesktop ? 40 : 120,
              maxWidth: isDesktop ? 1120 : undefined,
              width: '100%',
              alignSelf: 'center',
            }}
            refreshControl={
              <RefreshControl
                refreshing={isRefreshing}
                onRefresh={() => void fetchAnalytics(true)}
                tintColor="#0A0A0A"
              />
            }
          >
            {/* Segmented control: Mês / Ano */}
            <View className="flex-row bg-white border border-brand-border rounded-full p-1 mb-4">
              <Pressable
                onPress={() => handleChangePeriod('MONTH')}
                className={
                  period === 'MONTH'
                    ? 'flex-1 bg-brand-black rounded-full py-2.5 items-center'
                    : 'flex-1 rounded-full py-2.5 items-center'
                }
              >
                <Text
                  className={
                    period === 'MONTH'
                      ? 'font-poppins-semibold text-white text-xs'
                      : 'font-poppins-medium text-brand-muted text-xs'
                  }
                >
                  Mês
                </Text>
              </Pressable>

              <Pressable
                onPress={() => handleChangePeriod('YEAR')}
                className={
                  period === 'YEAR'
                    ? 'flex-1 bg-brand-black rounded-full py-2.5 items-center'
                    : 'flex-1 rounded-full py-2.5 items-center'
                }
              >
                <Text
                  className={
                    period === 'YEAR'
                      ? 'font-poppins-semibold text-white text-xs'
                      : 'font-poppins-medium text-brand-muted text-xs'
                  }
                >
                  Ano
                </Text>
              </Pressable>
            </View>

            {/* Period navigator */}
            <View className="flex-row items-center justify-between mb-5">
              <Pressable
                onPress={handlePreviousPeriod}
                className="w-9 h-9 rounded-full bg-white border border-brand-border items-center justify-center active:opacity-80"
              >
                <Ionicons name="chevron-back" size={18} color="#0A0A0A" />
              </Pressable>

              <View className="flex-row items-center gap-2">
                <Text className="font-poppins-semibold text-brand-black text-base">
                  {period === 'MONTH'
                    ? formatMonthYearPtBr(year, month)
                    : String(year)}
                </Text>
                {isLoading && balance ? (
                  <ActivityIndicator size="small" color="#0A0A0A" />
                ) : null}
              </View>

              <Pressable
                onPress={handleNextPeriod}
                className="w-9 h-9 rounded-full bg-white border border-brand-border items-center justify-center active:opacity-80"
              >
                <Ionicons name="chevron-forward" size={18} color="#0A0A0A" />
              </Pressable>
            </View>

            {error ? (
              <View className="mb-4 rounded-2xl bg-red-50 border border-red-200 px-4 py-3">
                <Text className="font-poppins-medium text-red-600 text-xs">
                  {error}
                </Text>
              </View>
            ) : null}

            {isLoading && !balance ? (
              <View className="gap-5">
                <SkeletonBlock height={224} />
                <SkeletonBlock height={208} />
              </View>
            ) : (
              <FadeInView
                style={[
                  isDesktop
                    ? { flexDirection: 'row', gap: 24, alignItems: 'flex-start' }
                    : undefined,
                  isLoading && balance ? { opacity: 0.55 } : undefined,
                ]}
              >
                {/* Monochrome Balance Bar Chart */}
                <View
                  style={isDesktop ? { flex: 1 } : undefined}
                  className="bg-brand-card rounded-2xl p-5 border border-brand-border mb-6"
                >
                  <View className="flex-row items-center justify-between mb-4">
                    <Text className="font-poppins-semibold text-brand-black text-sm">
                      Balanço (Receitas x Despesas)
                    </Text>
                  </View>

                  <View className="flex-row items-center gap-4 mb-4">
                    <View className="flex-row items-center">
                      <View className="w-3 h-3 rounded-sm bg-brand-black mr-1.5" />
                      <Text className="font-poppins text-brand-muted text-xs">
                        Receitas
                      </Text>
                    </View>
                    <View className="flex-row items-center">
                      <View className="w-3 h-3 rounded-sm bg-neutral-400 mr-1.5" />
                      <Text className="font-poppins text-brand-muted text-xs">
                        Despesas
                      </Text>
                    </View>
                  </View>

                  {maxBucketCents === 0 ? (
                    <View className="py-8 items-center">
                      <Text className="font-poppins text-brand-muted text-xs text-center">
                        Sem movimentações neste período para exibir no gráfico.
                      </Text>
                    </View>
                  ) : (
                    <>
                      <View className="flex-row items-end justify-between pt-2 pb-1">
                        {buckets.map((bucket, idx) => {
                          const isSelected = selectedBucketIndex === idx;
                          const isYearly = period === 'YEAR';
                          const incomeHeight = computeBarHeight(
                            bucket.incomeCents,
                            maxBucketCents
                          );
                          const expenseHeight = computeBarHeight(
                            bucket.expenseCents,
                            maxBucketCents
                          );
                          return (
                            <Pressable
                              key={bucket.label}
                              onPress={() =>
                                setSelectedBucketIndex(isSelected ? null : idx)
                              }
                              className={
                                isSelected
                                  ? 'flex-1 items-center py-2 rounded-xl bg-brand-surface border border-brand-border'
                                  : 'flex-1 items-center py-2 rounded-xl'
                              }
                            >
                              <View
                                style={{ height: BAR_MAX_HEIGHT }}
                                className={
                                  isYearly
                                    ? 'flex-row items-end gap-0.5'
                                    : 'flex-row items-end gap-1.5'
                                }
                              >
                                <AnimatedVerticalBar
                                  height={incomeHeight}
                                  width={isYearly ? 8 : 14}
                                  color="#0A0A0A"
                                  radius={isYearly ? 3 : 6}
                                />
                                <AnimatedVerticalBar
                                  height={expenseHeight}
                                  width={isYearly ? 8 : 14}
                                  color="#A3A3A3"
                                  radius={isYearly ? 3 : 6}
                                />
                              </View>
                              <Text
                                className={
                                  isYearly
                                    ? 'font-poppins-medium text-brand-muted text-[9px] mt-2'
                                    : 'font-poppins-medium text-brand-muted text-[11px] mt-2'
                                }
                              >
                                {bucket.label}
                              </Text>
                            </Pressable>
                          );
                        })}
                      </View>

                      {selectedBucket ? (
                        <View className="mt-3 pt-3 border-t border-brand-border flex-row items-center justify-between">
                          <Text className="font-poppins-semibold text-brand-black text-xs">
                            {selectedBucket.label}
                          </Text>
                          <Text className="font-poppins text-brand-black text-xs">
                            Rec: {formatCurrency(selectedBucket.incomeCents)} ·
                            Desp:{' '}
                            {selectedBucket.expenseCents > 0
                              ? formatCurrency(-selectedBucket.expenseCents)
                              : formatCurrency(0)}
                          </Text>
                        </View>
                      ) : (
                        <Text className="font-poppins text-brand-muted text-[11px] mt-3">
                          {isDesktop
                            ? 'Clique em uma barra para ver os valores detalhados.'
                            : 'Toque em uma barra para ver os valores detalhados.'}
                        </Text>
                      )}
                    </>
                  )}
                </View>

                {/* Monochrome Category Comparison Chart */}
                <View
                  style={isDesktop ? { flex: 1.15 } : undefined}
                  className="bg-brand-card rounded-2xl p-5 border border-brand-border"
                >
                  <View className="flex-row items-center justify-between mb-4">
                    <Text className="font-poppins-semibold text-brand-black text-sm">
                      Por categoria
                    </Text>
                    <AnimatedCurrencyText
                      cents={
                        categoryType === 'EXPENSE' && totalCategoryCents > 0
                          ? -totalCategoryCents
                          : totalCategoryCents
                      }
                      className="font-poppins-semibold text-brand-black text-xs"
                    />
                  </View>

                  <View className="flex-row bg-brand-surface border border-brand-border rounded-full p-1 mb-5">
                    <Pressable
                      onPress={() => {
                        setCategoryType('EXPENSE');
                        setSelectedCategoryId(null);
                      }}
                      className={
                        categoryType === 'EXPENSE'
                          ? 'flex-1 bg-brand-black rounded-full py-2 items-center'
                          : 'flex-1 rounded-full py-2 items-center'
                      }
                    >
                      <Text
                        className={
                          categoryType === 'EXPENSE'
                            ? 'font-poppins-semibold text-white text-xs'
                            : 'font-poppins-medium text-brand-muted text-xs'
                        }
                      >
                        Despesas
                      </Text>
                    </Pressable>

                    <Pressable
                      onPress={() => {
                        setCategoryType('INCOME');
                        setSelectedCategoryId(null);
                      }}
                      className={
                        categoryType === 'INCOME'
                          ? 'flex-1 bg-brand-black rounded-full py-2 items-center'
                          : 'flex-1 rounded-full py-2 items-center'
                      }
                    >
                      <Text
                        className={
                          categoryType === 'INCOME'
                            ? 'font-poppins-semibold text-white text-xs'
                            : 'font-poppins-medium text-brand-muted text-xs'
                        }
                      >
                        Receitas
                      </Text>
                    </Pressable>
                  </View>

                  {/* Period-over-period comparison summary */}
                  <View className="bg-brand-surface rounded-2xl p-4 border border-brand-border mb-5">
                    <View className="flex-row items-center justify-between">
                      <Text className="font-poppins-semibold text-brand-black text-xs">
                        Comparativo com {previousPeriodLabel}
                      </Text>
                      {deltaCategoryPercent !== null ? (
                        <View className="bg-white border border-brand-border rounded-full px-2.5 py-0.5">
                          <Text className="font-poppins-semibold text-brand-black text-[11px]">
                            {deltaCategoryPercent > 0
                              ? `+${deltaCategoryPercent}%`
                              : `${deltaCategoryPercent}%`}
                          </Text>
                        </View>
                      ) : null}
                    </View>

                    <Text className="font-poppins text-brand-black text-xs mt-1.5 leading-5">
                      {deltaCategoryCents === 0
                        ? `Mesmo valor do ${previousPeriodLabel} (${formatCurrency(previousTotalCategoryCents)}).`
                        : deltaCategoryCents > 0
                          ? `${formatCurrency(deltaCategoryCents)} a mais ${comparisonVerb} em relação ao ${previousPeriodLabel} (${formatCurrency(previousTotalCategoryCents)}).`
                          : `${formatCurrency(-deltaCategoryCents)} a menos ${comparisonVerb} em relação ao ${previousPeriodLabel} (${formatCurrency(previousTotalCategoryCents)}).`}
                    </Text>

                    {categoryChanges.length > 0 ? (
                      <View className="mt-3 pt-3 border-t border-brand-border gap-2">
                        <Text className="font-poppins-medium text-brand-muted text-[11px]">
                          Maiores mudanças por categoria
                        </Text>
                        {categoryChanges.slice(0, 3).map((change) => {
                          const isIncrease = change.deltaAmountCents > 0;
                          return (
                            <View
                              key={change.categoryId}
                              className="flex-row items-center justify-between"
                            >
                              <View className="flex-row items-center flex-1 pr-2">
                                <Ionicons
                                  name={
                                    isIncrease
                                      ? 'arrow-up-outline'
                                      : 'arrow-down-outline'
                                  }
                                  size={13}
                                  color="#0A0A0A"
                                />
                                <Text
                                  numberOfLines={1}
                                  className="font-poppins-medium text-brand-black text-xs ml-1.5"
                                >
                                  {change.categoryName}
                                </Text>
                              </View>
                              <Text className="font-poppins-semibold text-brand-black text-xs">
                                {isIncrease
                                  ? `+ ${formatCurrency(change.deltaAmountCents)}`
                                  : `- ${formatCurrency(-change.deltaAmountCents)}`}
                                {change.deltaPercentage !== null
                                  ? ` (${change.deltaPercentage > 0 ? '+' : ''}${change.deltaPercentage}%)`
                                  : ' (novo)'}
                              </Text>
                            </View>
                          );
                        })}
                      </View>
                    ) : null}
                  </View>

                  {categories.length === 0 ? (
                    <View className="py-6 items-center">
                      <Text className="font-poppins text-brand-muted text-xs text-center">
                        Nenhum lançamento encontrado nesta visão.
                      </Text>
                    </View>
                  ) : (
                    <>
                      <DonutChart
                        slices={donutSlices}
                        totalCents={totalCategoryCents}
                        isExpense={categoryType === 'EXPENSE'}
                        selectedId={selectedCategoryId}
                        onSelect={setSelectedCategoryId}
                      />

                      <View className="gap-4">
                        {categories.map((cat, idx) => {
                          const shade =
                            MONOCHROME_SHADES[
                              Math.min(idx, MONOCHROME_SHADES.length - 1)
                            ];
                          const barWidthPercent = Math.max(
                            4,
                            Math.min(100, cat.percentage)
                          );
                          const isSelected =
                            selectedCategoryId === cat.categoryId;
                          return (
                            <Pressable
                              key={cat.categoryId}
                              onPress={() =>
                                setSelectedCategoryId(
                                  isSelected ? null : cat.categoryId
                                )
                              }
                              className={
                                isSelected
                                  ? 'rounded-xl bg-brand-surface border border-brand-border p-2.5 -mx-2.5'
                                  : ''
                              }
                            >
                              <View className="flex-row items-center justify-between mb-1.5">
                                <View className="flex-row items-center flex-1 pr-3">
                                  <Text
                                    numberOfLines={1}
                                    className="font-poppins-medium text-brand-black text-xs"
                                  >
                                    {cat.categoryName}
                                  </Text>
                                  <Text className="font-poppins text-brand-muted text-[11px] ml-2">
                                    {cat.percentage}%
                                  </Text>
                                </View>
                                <Text className="font-poppins-semibold text-brand-black text-xs">
                                  {categoryType === 'EXPENSE'
                                    ? formatCurrency(-cat.amountCents)
                                    : formatCurrency(cat.amountCents)}
                                </Text>
                              </View>
                              <AnimatedProgressBar
                                percent={barWidthPercent}
                                trackHeight={10}
                                trackColor="#F5F5F5"
                                fillColor={shade}
                              />
                            </Pressable>
                          );
                        })}
                      </View>
                    </>
                  )}

                  {categoryType === 'EXPENSE' ? (
                    <Text className="font-poppins text-brand-muted text-[11px] mt-5">
                      Compras no cartão entram neste gráfico na data do
                      pagamento da fatura.
                    </Text>
                  ) : null}
                </View>
              </FadeInView>
            )}
          </ScrollView>
        </View>
      </View>
    </SafeAreaView>
  );
}
