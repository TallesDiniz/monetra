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
  extractDigitsToCents,
  formatCurrency,
  formatShortPtBrDate,
  isValidIsoDate,
  type AccountResponse,
  type GoalItemResponse,
  type GoalPriority,
  type GoalResponse,
  type GoalType,
} from '@financas/shared';
import {
  AnimatedCurrencyText,
  AnimatedProgressBar,
  FadeInView,
  SkeletonBlock,
} from '../../components/AnimatedUi';
import { DateField } from '../../components/DateField';
import { useResponsiveLayout } from '../../hooks/useResponsiveLayout';
import { accountsApi, goalsApi } from '../../services/api';

type GoalFilter = 'ALL' | GoalType;

export default function GoalsScreen() {
  const router = useRouter();
  const { isDesktop } = useResponsiveLayout();

  const [filter, setFilter] = useState<GoalFilter>('ALL');
  const [goals, setGoals] = useState<GoalResponse[]>([]);
  const [accounts, setAccounts] = useState<AccountResponse[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [isRefreshing, setIsRefreshing] = useState(false);
  const [screenError, setScreenError] = useState<string | null>(null);

  // Create / Edit Goal modal
  const [goalModalOpen, setGoalModalOpen] = useState(false);
  const [editingGoal, setEditingGoal] = useState<GoalResponse | null>(null);
  const [goalType, setGoalType] = useState<GoalType>('FINANCIAL');
  const [goalPriority, setGoalPriority] = useState<GoalPriority>('ESSENTIAL');
  const [goalTitle, setGoalTitle] = useState('');
  const [goalDescription, setGoalDescription] = useState('');
  const [goalTargetCents, setGoalTargetCents] = useState(0);
  const [goalCurrentCents, setGoalCurrentCents] = useState(0);
  const [goalLinkedAccountId, setGoalLinkedAccountId] = useState<number | null>(null);
  const [goalTargetDate, setGoalTargetDate] = useState('');
  const [goalModalError, setGoalModalError] = useState<string | null>(null);
  const [isSavingGoal, setIsSavingGoal] = useState(false);

  // Contribute modal
  const [contributingGoal, setContributingGoal] = useState<GoalResponse | null>(null);
  const [contributeAmountCents, setContributeAmountCents] = useState(0);
  const [contributeMode, setContributeMode] = useState<'ADD' | 'SUB'>('ADD');
  const [contributeError, setContributeError] = useState<string | null>(null);
  const [isContributing, setIsContributing] = useState(false);

  // Add Shopping Item modal
  const [addingItemGoal, setAddingItemGoal] = useState<GoalResponse | null>(null);
  const [itemTitle, setItemTitle] = useState('');
  const [itemCostCents, setItemCostCents] = useState(0);
  const [itemModalError, setItemModalError] = useState<string | null>(null);
  const [isSavingItem, setIsSavingItem] = useState(false);

  const fetchData = useCallback(async (refreshing = false) => {
    if (refreshing) {
      setIsRefreshing(true);
    } else {
      setIsLoading(true);
    }
    setScreenError(null);
    try {
      const [goalList, accountList] = await Promise.all([
        goalsApi.list(false),
        accountsApi.list(false),
      ]);
      setGoals(goalList);
      setAccounts(accountList);
    } catch (err) {
      setScreenError(
        err instanceof ApiError
          ? err.message
          : 'Não foi possível carregar suas metas.'
      );
    } finally {
      setIsLoading(false);
      setIsRefreshing(false);
    }
  }, []);

  useFocusEffect(
    useCallback(() => {
      void fetchData(false);
    }, [fetchData])
  );

  function openCreateModal() {
    setEditingGoal(null);
    setGoalType(filter === 'SHOPPING' ? 'SHOPPING' : 'FINANCIAL');
    setGoalPriority('ESSENTIAL');
    setGoalTitle('');
    setGoalDescription('');
    setGoalTargetCents(0);
    setGoalCurrentCents(0);
    setGoalLinkedAccountId(null);
    setGoalTargetDate('');
    setGoalModalError(null);
    setGoalModalOpen(true);
  }

  function openEditModal(goal: GoalResponse) {
    setEditingGoal(goal);
    setGoalType(goal.type);
    setGoalPriority(goal.priority);
    setGoalTitle(goal.title);
    setGoalDescription(goal.description ?? '');
    setGoalTargetCents(goal.targetAmountCents);
    setGoalCurrentCents(goal.currentAmountCents);
    setGoalLinkedAccountId(goal.linkedAccountId);
    setGoalTargetDate(goal.targetDate ?? '');
    setGoalModalError(null);
    setGoalModalOpen(true);
  }

  async function handleSaveGoal() {
    setGoalModalError(null);
    const trimmedTitle = goalTitle.trim();
    if (!trimmedTitle) {
      setGoalModalError('Informe um título para a meta.');
      return;
    }
    if (goalType === 'FINANCIAL' && goalTargetCents <= 0) {
      setGoalModalError('Informe um valor alvo maior que zero.');
      return;
    }
    if (goalTargetDate && !isValidIsoDate(goalTargetDate)) {
      setGoalModalError('Informe uma data alvo válida.');
      return;
    }

    setIsSavingGoal(true);
    try {
      if (editingGoal) {
        const updated = await goalsApi.update(editingGoal.id, {
          title: trimmedTitle,
          description: goalDescription.trim() || null,
          priority: goalPriority,
          targetAmountCents: goalType === 'FINANCIAL' ? goalTargetCents : 0,
          currentAmountCents:
            goalType === 'FINANCIAL' && goalLinkedAccountId === null
              ? goalCurrentCents
              : 0,
          linkedAccountId: goalType === 'FINANCIAL' ? goalLinkedAccountId : null,
          targetDate: goalTargetDate || null,
        });
        setGoals((prev) => prev.map((g) => (g.id === updated.id ? updated : g)));
      } else {
        const created = await goalsApi.create({
          title: trimmedTitle,
          description: goalDescription.trim() || null,
          type: goalType,
          priority: goalPriority,
          targetAmountCents: goalType === 'FINANCIAL' ? goalTargetCents : 0,
          currentAmountCents:
            goalType === 'FINANCIAL' && goalLinkedAccountId === null
              ? goalCurrentCents
              : 0,
          linkedAccountId: goalType === 'FINANCIAL' ? goalLinkedAccountId : null,
          targetDate: goalTargetDate || null,
        });
        setGoals((prev) => [created, ...prev]);
      }
      setGoalModalOpen(false);
    } catch (err) {
      setGoalModalError(
        err instanceof ApiError ? err.message : 'Não foi possível salvar a meta.'
      );
    } finally {
      setIsSavingGoal(false);
    }
  }

  async function handleDeleteGoal(goal: GoalResponse) {
    setScreenError(null);
    try {
      await goalsApi.delete(goal.id);
      setGoals((prev) => prev.filter((g) => g.id !== goal.id));
    } catch (err) {
      setScreenError(
        err instanceof ApiError ? err.message : 'Não foi possível excluir a meta.'
      );
    }
  }

  async function handleContribute() {
    if (!contributingGoal) {
      return;
    }
    setContributeError(null);
    if (contributeAmountCents <= 0) {
      setContributeError('Informe um valor maior que zero.');
      return;
    }

    setIsContributing(true);
    try {
      const signedAmount =
        contributeMode === 'ADD' ? contributeAmountCents : -contributeAmountCents;
      const updated = await goalsApi.contribute(contributingGoal.id, {
        amountCents: signedAmount,
      });
      setGoals((prev) => prev.map((g) => (g.id === updated.id ? updated : g)));
      setContributingGoal(null);
    } catch (err) {
      setContributeError(
        err instanceof ApiError
          ? err.message
          : 'Não foi possível atualizar o valor.'
      );
    } finally {
      setIsContributing(false);
    }
  }

  async function handleAddItem() {
    if (!addingItemGoal) {
      return;
    }
    setItemModalError(null);
    if (!itemTitle.trim()) {
      setItemModalError('Informe o nome do item.');
      return;
    }
    setIsSavingItem(true);
    try {
      const updated = await goalsApi.addItem(addingItemGoal.id, {
        title: itemTitle.trim(),
        estimatedCostCents: itemCostCents,
      });
      setGoals((prev) => prev.map((g) => (g.id === updated.id ? updated : g)));
      setAddingItemGoal(null);
    } catch (err) {
      setItemModalError(
        err instanceof ApiError
          ? err.message
          : 'Não foi possível adicionar o item.'
      );
    } finally {
      setIsSavingItem(false);
    }
  }

  async function handleToggleItem(goal: GoalResponse, item: GoalItemResponse) {
    try {
      const updated = await goalsApi.updateItem(goal.id, item.id, {
        purchased: !item.purchased,
      });
      setGoals((prev) => prev.map((g) => (g.id === updated.id ? updated : g)));
    } catch (err) {
      setScreenError(
        err instanceof ApiError ? err.message : 'Não foi possível atualizar o item.'
      );
    }
  }

  async function handleDeleteItem(goal: GoalResponse, item: GoalItemResponse) {
    try {
      const updated = await goalsApi.deleteItem(goal.id, item.id);
      setGoals((prev) => prev.map((g) => (g.id === updated.id ? updated : g)));
    } catch (err) {
      setScreenError(
        err instanceof ApiError ? err.message : 'Não foi possível remover o item.'
      );
    }
  }

  const filteredGoals =
    filter === 'ALL' ? goals : goals.filter((g) => g.type === filter);

  const totalTargetCents = filteredGoals.reduce(
    (sum, g) => sum + g.targetAmountCents,
    0
  );
  const totalCurrentCents = filteredGoals.reduce(
    (sum, g) => sum + g.currentAmountCents,
    0
  );
  const totalRemainingCents = filteredGoals.reduce(
    (sum, g) => sum + g.remainingAmountCents,
    0
  );
  const overallPercent =
    totalTargetCents > 0
      ? totalCurrentCents >= totalTargetCents
        ? 100
        : Math.min(99, Math.round((totalCurrentCents / totalTargetCents) * 100))
      : 0;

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
                  Metas & Compras
                </Text>
                <Text
                  numberOfLines={1}
                  className="font-poppins text-neutral-400 text-xs mt-0.5"
                >
                  Objetivos e listas de compras
                </Text>
              </View>
            </View>

            <Pressable
              onPress={openCreateModal}
              className="bg-white rounded-full px-3.5 py-2 shrink-0 active:opacity-80"
            >
              <Text className="font-poppins-semibold text-brand-black text-xs">
                + Nova meta
              </Text>
            </Pressable>
          </View>

          <View className="flex-row items-center justify-between mt-5">
            <View className="flex-1 pr-4">
              <Text className="font-poppins text-neutral-400 text-xs">
                Acumulado / Comprado
              </Text>
              <AnimatedCurrencyText
                cents={totalCurrentCents}
                numberOfLines={1}
                adjustsFontSizeToFit
                className="font-poppins-bold text-white text-xl mt-1"
              />
            </View>

            <View className="w-px h-10 bg-neutral-700" />

            <View className="flex-1 pl-4">
              <Text className="font-poppins text-neutral-400 text-xs">
                Falta planejado
              </Text>
              <AnimatedCurrencyText
                cents={totalRemainingCents}
                numberOfLines={1}
                adjustsFontSizeToFit
                className="font-poppins-bold text-white text-xl mt-1"
              />
            </View>
          </View>

          <View className="mt-4">
            <AnimatedProgressBar
              percent={overallPercent}
              trackHeight={10}
              trackColor="#262626"
              fillColor="#FFFFFF"
            />
            <View className="flex-row items-center justify-between mt-2">
              <Text className="font-poppins text-neutral-400 text-[11px]">
                Total alvo: {formatCurrency(totalTargetCents)}
              </Text>
              <Text className="font-poppins-medium text-neutral-300 text-[11px]">
                {overallPercent}% concluído
              </Text>
            </View>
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
                onRefresh={() => void fetchData(true)}
                tintColor="#0A0A0A"
              />
            }
          >
            {/* Segmented filter */}
            <View className="flex-row bg-white border border-brand-border rounded-full p-1 mb-5">
              {(
                [
                  { key: 'ALL', label: 'Todas' },
                  { key: 'FINANCIAL', label: 'Financeiras' },
                  { key: 'SHOPPING', label: 'Compras' },
                ] as const
              ).map((tab) => {
                const active = filter === tab.key;
                return (
                  <Pressable
                    key={tab.key}
                    onPress={() => setFilter(tab.key)}
                    className={
                      active
                        ? 'flex-1 bg-brand-black rounded-full py-2.5 items-center'
                        : 'flex-1 rounded-full py-2.5 items-center'
                    }
                  >
                    <Text
                      className={
                        active
                          ? 'font-poppins-semibold text-white text-xs'
                          : 'font-poppins-medium text-brand-muted text-xs'
                      }
                    >
                      {tab.label}
                    </Text>
                  </Pressable>
                );
              })}
            </View>

            {screenError ? (
              <View className="mb-4 rounded-2xl bg-neutral-200 border border-neutral-400 px-4 py-3">
                <Text className="font-poppins-medium text-brand-black text-xs">
                  {screenError}
                </Text>
              </View>
            ) : null}

            {isLoading && goals.length === 0 ? (
              <View className="gap-4">
                <SkeletonBlock height={140} />
                <SkeletonBlock height={140} />
              </View>
            ) : filteredGoals.length === 0 ? (
              <View className="bg-brand-card rounded-2xl p-6 border border-brand-border items-center">
                <Text className="font-poppins-semibold text-brand-black text-base">
                  Nenhuma meta cadastrada
                </Text>
                <Text className="font-poppins text-brand-muted text-xs text-center mt-1 mb-5">
                  Crie metas financeiras (reserva, viagem) ou listas de compras
                  com custo estimado para acompanhar seu progresso.
                </Text>
                <Pressable
                  onPress={openCreateModal}
                  className="bg-brand-black rounded-full px-6 py-3 active:opacity-80"
                >
                  <Text className="font-poppins-semibold text-white text-sm">
                    Criar primeira meta
                  </Text>
                </Pressable>
              </View>
            ) : (
              <FadeInView
                style={
                  isDesktop
                    ? {
                        flexDirection: 'row',
                        flexWrap: 'wrap',
                        gap: 20,
                        alignItems: 'flex-start',
                      }
                    : { gap: 16 }
                }
              >
                {filteredGoals.map((goal) => {
                  const purchasedCount = goal.items.filter(
                    (i) => i.purchased
                  ).length;
                  return (
                    <View
                      key={goal.id}
                      style={
                        isDesktop
                          ? { width: '48.5%' }
                          : undefined
                      }
                      className="bg-brand-card rounded-2xl p-5 border border-brand-border"
                    >
                      <View className="flex-row items-start justify-between">
                        <View className="flex-1 pr-3">
                          <View className="flex-row items-center gap-2 flex-wrap mb-1">
                            <View className="bg-brand-surface border border-brand-border rounded-full px-2.5 py-0.5">
                              <Text className="font-poppins-medium text-brand-black text-[10px]">
                                {goal.type === 'FINANCIAL'
                                  ? 'Financeira'
                                  : 'Compras'}
                              </Text>
                            </View>
                            {goal.priority === 'OPTIONAL' ? (
                              <View className="bg-brand-surface border border-brand-border rounded-full px-2.5 py-0.5">
                                <Text className="font-poppins text-brand-muted text-[10px]">
                                  Opcional
                                </Text>
                              </View>
                            ) : null}
                            {goal.completed ? (
                              <View className="bg-brand-black rounded-full px-2.5 py-0.5">
                                <Text className="font-poppins-semibold text-white text-[10px]">
                                  Concluída
                                </Text>
                              </View>
                            ) : null}
                          </View>

                          <Text className="font-poppins-semibold text-brand-black text-base">
                            {goal.title}
                          </Text>
                          {goal.description ? (
                            <Text className="font-poppins text-brand-muted text-xs mt-0.5">
                              {goal.description}
                            </Text>
                          ) : null}
                        </View>

                        <View className="flex-row gap-1.5">
                          <Pressable
                            onPress={() => openEditModal(goal)}
                            className="w-8 h-8 rounded-full bg-brand-surface border border-brand-border items-center justify-center active:opacity-80"
                          >
                            <Ionicons
                              name="pencil-outline"
                              size={14}
                              color="#0A0A0A"
                            />
                          </Pressable>
                          <Pressable
                            onPress={() => void handleDeleteGoal(goal)}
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

                      {/* Progress bar + numbers */}
                      <View className="mt-4">
                        <View className="flex-row items-end justify-between mb-2">
                          <View>
                            <Text className="font-poppins-bold text-brand-black text-lg">
                              {formatCurrency(goal.currentAmountCents)}
                            </Text>
                            <Text className="font-poppins text-brand-muted text-[11px]">
                              de {formatCurrency(goal.targetAmountCents)} · Faltam{' '}
                              {formatCurrency(goal.remainingAmountCents)}
                            </Text>
                          </View>
                          <Text className="font-poppins-semibold text-brand-black text-sm">
                            {goal.progressPercent}%
                          </Text>
                        </View>

                        <AnimatedProgressBar
                          percent={goal.progressPercent}
                          trackHeight={10}
                          trackColor="#F5F5F5"
                          fillColor="#0A0A0A"
                        />

                        {goal.linkedAccountName ? (
                          <Text className="font-poppins text-brand-muted text-[11px] mt-2">
                            Vinculada à conta: {goal.linkedAccountName} (saldo automático)
                          </Text>
                        ) : null}
                        {goal.targetDate ? (
                          <Text className="font-poppins text-brand-muted text-[11px] mt-1">
                            Prazo: {formatShortPtBrDate(goal.targetDate)}
                          </Text>
                        ) : null}
                      </View>

                      {/* Actions for FINANCIAL (manual) */}
                      {goal.type === 'FINANCIAL' && !goal.linkedAccountId ? (
                        <Pressable
                          onPress={() => {
                            setContributingGoal(goal);
                            setContributeAmountCents(0);
                            setContributeMode('ADD');
                            setContributeError(null);
                          }}
                          className="mt-4 bg-brand-black rounded-full py-2.5 items-center active:opacity-80"
                        >
                          <Text className="font-poppins-semibold text-white text-xs">
                            + Registrar aporte / ajuste
                          </Text>
                        </Pressable>
                      ) : null}

                      {/* Shopping checklist */}
                      {goal.type === 'SHOPPING' ? (
                        <View className="mt-4 pt-4 border-t border-brand-border">
                          <View className="flex-row items-center justify-between mb-3">
                            <Text className="font-poppins-medium text-brand-muted text-xs">
                              Itens ({purchasedCount}/{goal.items.length})
                            </Text>
                            <Pressable
                              onPress={() => {
                                setAddingItemGoal(goal);
                                setItemTitle('');
                                setItemCostCents(0);
                                setItemModalError(null);
                              }}
                              className="bg-brand-black rounded-full px-3 py-1 active:opacity-80"
                            >
                              <Text className="font-poppins-semibold text-white text-[11px]">
                                + Item
                              </Text>
                            </Pressable>
                          </View>

                          {goal.items.length === 0 ? (
                            <Text className="font-poppins text-brand-muted text-xs">
                              Nenhum item adicionado ainda.
                            </Text>
                          ) : (
                            <View className="gap-2">
                              {goal.items.map((item) => (
                                <View
                                  key={item.id}
                                  className="flex-row items-center justify-between bg-brand-surface rounded-xl px-3 py-2.5 border border-brand-border"
                                >
                                  <Pressable
                                    onPress={() =>
                                      void handleToggleItem(goal, item)
                                    }
                                    className="flex-row items-center flex-1 pr-2"
                                  >
                                    <Ionicons
                                      name={
                                        item.purchased
                                          ? 'checkbox'
                                          : 'square-outline'
                                      }
                                      size={18}
                                      color="#0A0A0A"
                                    />
                                    <Text
                                      numberOfLines={1}
                                      className={
                                        item.purchased
                                          ? 'font-poppins text-brand-muted text-xs ml-2 line-through flex-1'
                                          : 'font-poppins-medium text-brand-black text-xs ml-2 flex-1'
                                      }
                                    >
                                      {item.title}
                                    </Text>
                                  </Pressable>

                                  <View className="flex-row items-center gap-2">
                                    <Text className="font-poppins-semibold text-brand-black text-xs">
                                      {formatCurrency(item.estimatedCostCents)}
                                    </Text>
                                    <Pressable
                                      onPress={() =>
                                        void handleDeleteItem(goal, item)
                                      }
                                      className="p-1 active:opacity-70"
                                    >
                                      <Ionicons
                                        name="close-outline"
                                        size={16}
                                        color="#737373"
                                      />
                                    </Pressable>
                                  </View>
                                </View>
                              ))}
                            </View>
                          )}
                        </View>
                      ) : null}
                    </View>
                  );
                })}
              </FadeInView>
            )}
          </ScrollView>
        </View>
      </View>

      {/* Modal Criar / Editar Meta */}
      <Modal
        visible={goalModalOpen}
        transparent
        animationType="fade"
        onRequestClose={() => {
          if (!isSavingGoal) {
            setGoalModalOpen(false);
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
                {editingGoal ? 'Editar meta' : 'Nova meta'}
              </Text>

              {goalModalError ? (
                <View className="mb-3 rounded-xl bg-red-50 border border-red-200 px-3 py-2">
                  <Text className="font-poppins-medium text-red-600 text-xs">
                    {goalModalError}
                  </Text>
                </View>
              ) : null}

              <View className="gap-3">
                {!editingGoal ? (
                  <View className="flex-row bg-brand-surface border border-brand-border rounded-full p-1">
                    <Pressable
                      onPress={() => setGoalType('FINANCIAL')}
                      className={
                        goalType === 'FINANCIAL'
                          ? 'flex-1 bg-brand-black rounded-full py-2 items-center'
                          : 'flex-1 rounded-full py-2 items-center'
                      }
                    >
                      <Text
                        className={
                          goalType === 'FINANCIAL'
                            ? 'font-poppins-semibold text-white text-xs'
                            : 'font-poppins text-brand-muted text-xs'
                        }
                      >
                        Financeira
                      </Text>
                    </Pressable>
                    <Pressable
                      onPress={() => setGoalType('SHOPPING')}
                      className={
                        goalType === 'SHOPPING'
                          ? 'flex-1 bg-brand-black rounded-full py-2 items-center'
                          : 'flex-1 rounded-full py-2 items-center'
                      }
                    >
                      <Text
                        className={
                          goalType === 'SHOPPING'
                            ? 'font-poppins-semibold text-white text-xs'
                            : 'font-poppins text-brand-muted text-xs'
                        }
                      >
                        Lista de compras
                      </Text>
                    </Pressable>
                  </View>
                ) : null}

                <View>
                  <Text className="font-poppins-medium text-brand-black text-xs mb-1">
                    Título
                  </Text>
                  <TextInput
                    value={goalTitle}
                    onChangeText={setGoalTitle}
                    onSubmitEditing={() => void handleSaveGoal()}
                    returnKeyType="done"
                    placeholder={
                      goalType === 'FINANCIAL'
                        ? 'Ex.: Reserva de emergência'
                        : 'Ex.: Montar setup de trabalho'
                    }
                    placeholderTextColor="#9CA3AF"
                    className="bg-brand-surface border border-brand-border rounded-2xl px-4 py-3 font-poppins text-brand-black text-sm"
                  />
                </View>

                <View>
                  <Text className="font-poppins-medium text-brand-black text-xs mb-1">
                    Descrição (opcional)
                  </Text>
                  <TextInput
                    value={goalDescription}
                    onChangeText={setGoalDescription}
                    onSubmitEditing={() => void handleSaveGoal()}
                    returnKeyType="done"
                    placeholder="Detalhes da meta..."
                    placeholderTextColor="#9CA3AF"
                    className="bg-brand-surface border border-brand-border rounded-2xl px-4 py-3 font-poppins text-brand-black text-sm"
                  />
                </View>

                <View className="flex-row gap-2">
                  {(
                    [
                      { key: 'ESSENTIAL', label: 'Principal' },
                      { key: 'OPTIONAL', label: 'Opcional' },
                    ] as const
                  ).map((p) => (
                    <Pressable
                      key={p.key}
                      onPress={() => setGoalPriority(p.key)}
                      className={
                        goalPriority === p.key
                          ? 'flex-1 bg-brand-black rounded-full py-2 items-center'
                          : 'flex-1 bg-brand-surface border border-brand-border rounded-full py-2 items-center'
                      }
                    >
                      <Text
                        className={
                          goalPriority === p.key
                            ? 'font-poppins-semibold text-white text-xs'
                            : 'font-poppins text-brand-black text-xs'
                        }
                      >
                        {p.label}
                      </Text>
                    </Pressable>
                  ))}
                </View>

                {goalType === 'FINANCIAL' ? (
                  <>
                    <View>
                      <Text className="font-poppins-medium text-brand-black text-xs mb-1">
                        Valor alvo
                      </Text>
                      <TextInput
                        value={formatCurrency(goalTargetCents)}
                        onChangeText={(txt) =>
                          setGoalTargetCents(extractDigitsToCents(txt))
                        }
                        keyboardType="number-pad"
                        className="bg-brand-surface border border-brand-border rounded-2xl px-4 py-3 font-poppins-semibold text-brand-black text-sm"
                      />
                    </View>

                    <View>
                      <Text className="font-poppins-medium text-brand-black text-xs mb-1.5">
                        Vincular a uma conta (opcional)
                      </Text>
                      <View className="flex-row flex-wrap gap-2">
                        <Pressable
                          onPress={() => setGoalLinkedAccountId(null)}
                          className={
                            goalLinkedAccountId === null
                              ? 'rounded-full px-3.5 py-1.5 bg-brand-black border border-brand-black'
                              : 'rounded-full px-3.5 py-1.5 bg-brand-surface border border-brand-border'
                          }
                        >
                          <Text
                            className={
                              goalLinkedAccountId === null
                                ? 'font-poppins-medium text-white text-xs'
                                : 'font-poppins text-brand-black text-xs'
                            }
                          >
                            Aporte manual
                          </Text>
                        </Pressable>
                        {accounts.map((acc) => {
                          const selected = goalLinkedAccountId === acc.id;
                          return (
                            <Pressable
                              key={acc.id}
                              onPress={() => setGoalLinkedAccountId(acc.id)}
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
                                {acc.name}
                              </Text>
                            </Pressable>
                          );
                        })}
                      </View>
                    </View>

                    {goalLinkedAccountId === null ? (
                      <View>
                        <Text className="font-poppins-medium text-brand-black text-xs mb-1">
                          Valor já guardado
                        </Text>
                        <TextInput
                          value={formatCurrency(goalCurrentCents)}
                          onChangeText={(txt) =>
                            setGoalCurrentCents(extractDigitsToCents(txt))
                          }
                          keyboardType="number-pad"
                          className="bg-brand-surface border border-brand-border rounded-2xl px-4 py-3 font-poppins-semibold text-brand-black text-sm"
                        />
                      </View>
                    ) : null}
                  </>
                ) : null}

                <View>
                  <Text className="font-poppins-medium text-brand-black text-xs mb-1">
                    Data alvo (opcional)
                  </Text>
                  <DateField
                    value={goalTargetDate}
                    onChange={setGoalTargetDate}
                    disabled={isSavingGoal}
                  />
                </View>
              </View>

              <View className="flex-row gap-3 mt-6">
                <Pressable
                  onPress={() => setGoalModalOpen(false)}
                  disabled={isSavingGoal}
                  className="flex-1 bg-brand-surface border border-brand-border rounded-full py-3 items-center"
                >
                  <Text className="font-poppins-medium text-brand-black text-sm">
                    Cancelar
                  </Text>
                </Pressable>
                <Pressable
                  onPress={() => void handleSaveGoal()}
                  disabled={isSavingGoal}
                  className="flex-1 bg-brand-black rounded-full py-3 items-center"
                >
                  {isSavingGoal ? (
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

      {/* Modal Aporte Manual */}
      <Modal
        visible={contributingGoal !== null}
        transparent
        animationType="fade"
        onRequestClose={() => {
          if (!isContributing) {
            setContributingGoal(null);
          }
        }}
      >
        <View className="flex-1 bg-black/50 justify-center px-6">
          <View className="bg-white rounded-3xl p-6 w-full max-w-md self-center">
            <Text className="font-poppins-semibold text-brand-black text-lg mb-1">
              Atualizar progresso
            </Text>
            <Text className="font-poppins text-brand-muted text-xs mb-4">
              {contributingGoal?.title}
            </Text>

            {contributeError ? (
              <Text className="font-poppins text-brand-black text-xs mb-3">
                {contributeError}
              </Text>
            ) : null}

            <View className="flex-row bg-brand-surface border border-brand-border rounded-full p-1 mb-4">
              <Pressable
                onPress={() => setContributeMode('ADD')}
                className={
                  contributeMode === 'ADD'
                    ? 'flex-1 bg-brand-black rounded-full py-2 items-center'
                    : 'flex-1 rounded-full py-2 items-center'
                }
              >
                <Text
                  className={
                    contributeMode === 'ADD'
                      ? 'font-poppins-semibold text-white text-xs'
                      : 'font-poppins text-brand-muted text-xs'
                  }
                >
                  + Adicionar
                </Text>
              </Pressable>
              <Pressable
                onPress={() => setContributeMode('SUB')}
                className={
                  contributeMode === 'SUB'
                    ? 'flex-1 bg-brand-black rounded-full py-2 items-center'
                    : 'flex-1 rounded-full py-2 items-center'
                }
              >
                <Text
                  className={
                    contributeMode === 'SUB'
                      ? 'font-poppins-semibold text-white text-xs'
                      : 'font-poppins text-brand-muted text-xs'
                  }
                >
                  - Retirar
                </Text>
              </Pressable>
            </View>

            <TextInput
              value={formatCurrency(contributeAmountCents)}
              onChangeText={(txt) =>
                setContributeAmountCents(extractDigitsToCents(txt))
              }
              keyboardType="number-pad"
              className="bg-brand-surface border border-brand-border rounded-2xl px-4 py-3 font-poppins-bold text-brand-black text-xl mb-5"
            />

            <View className="flex-row gap-3">
              <Pressable
                onPress={() => setContributingGoal(null)}
                disabled={isContributing}
                className="flex-1 bg-brand-surface border border-brand-border rounded-full py-3 items-center"
              >
                <Text className="font-poppins-medium text-brand-black text-sm">
                  Cancelar
                </Text>
              </Pressable>
              <Pressable
                onPress={() => void handleContribute()}
                disabled={isContributing}
                className="flex-1 bg-brand-black rounded-full py-3 items-center"
              >
                {isContributing ? (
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

      {/* Modal Adicionar Item de Compra */}
      <Modal
        visible={addingItemGoal !== null}
        transparent
        animationType="fade"
        onRequestClose={() => {
          if (!isSavingItem) {
            setAddingItemGoal(null);
          }
        }}
      >
        <View className="flex-1 bg-black/50 justify-center px-6">
          <View className="bg-white rounded-3xl p-6 w-full max-w-md self-center">
            <Text className="font-poppins-semibold text-brand-black text-lg mb-1">
              Novo item de compra
            </Text>
            <Text className="font-poppins text-brand-muted text-xs mb-4">
              {addingItemGoal?.title}
            </Text>

            {itemModalError ? (
              <Text className="font-poppins text-brand-black text-xs mb-3">
                {itemModalError}
              </Text>
            ) : null}

            <View className="gap-3 mb-5">
              <View>
                <Text className="font-poppins-medium text-brand-black text-xs mb-1">
                  Nome do item
                </Text>
                <TextInput
                  value={itemTitle}
                  onChangeText={setItemTitle}
                  placeholder="Ex.: Monitor, Teclado..."
                  placeholderTextColor="#9CA3AF"
                  className="bg-brand-surface border border-brand-border rounded-2xl px-4 py-3 font-poppins text-brand-black text-sm"
                />
              </View>
              <View>
                <Text className="font-poppins-medium text-brand-black text-xs mb-1">
                  Custo estimado
                </Text>
                <TextInput
                  value={formatCurrency(itemCostCents)}
                  onChangeText={(txt) =>
                    setItemCostCents(extractDigitsToCents(txt))
                  }
                  keyboardType="number-pad"
                  className="bg-brand-surface border border-brand-border rounded-2xl px-4 py-3 font-poppins-semibold text-brand-black text-sm"
                />
              </View>
            </View>

            <View className="flex-row gap-3">
              <Pressable
                onPress={() => setAddingItemGoal(null)}
                disabled={isSavingItem}
                className="flex-1 bg-brand-surface border border-brand-border rounded-full py-3 items-center"
              >
                <Text className="font-poppins-medium text-brand-black text-sm">
                  Cancelar
                </Text>
              </Pressable>
              <Pressable
                onPress={() => void handleAddItem()}
                disabled={isSavingItem}
                className="flex-1 bg-brand-black rounded-full py-3 items-center"
              >
                {isSavingItem ? (
                  <ActivityIndicator color="#FFFFFF" />
                ) : (
                  <Text className="font-poppins-semibold text-white text-sm">
                    Adicionar
                  </Text>
                )}
              </Pressable>
            </View>
          </View>
        </View>
      </Modal>
    </SafeAreaView>
  );
}
