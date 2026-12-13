import { useEffect, useState } from 'react';
import {
  ActivityIndicator,
  KeyboardAvoidingView,
  Modal,
  Platform,
  Pressable,
  SafeAreaView,
  ScrollView,
  Text,
  TextInput,
  View,
} from 'react-native';
import { useLocalSearchParams, useRouter } from 'expo-router';
import { StatusBar } from 'expo-status-bar';
import { Ionicons } from '@expo/vector-icons';
import {
  ApiError,
  brDateToIso,
  extractDigitsToCents,
  formatCurrency,
  getTodayIsoDate,
  isoToBrDate,
  maskBrDateInput,
  validateTransactionForm,
  type AccountResponse,
  type CreditCardResponse,
  type TransactionFormErrors,
  type TransactionType,
} from '@financas/shared';
import { CategorySelectorCard } from '../../components/CategorySelectorCard';
import {
  accountsApi,
  creditCardsApi,
  transactionsApi,
} from '../../services/api';

type PaymentMethod = 'ACCOUNT' | 'CARD';

export default function NewTransactionModalScreen() {
  const router = useRouter();
  const params = useLocalSearchParams<{
    transactionId?: string;
    purchaseId?: string;
    mode?: string;
    cardId?: string;
  }>();
  const editingId = params.transactionId ? Number(params.transactionId) : null;
  const isEditingTransaction = editingId !== null && Number.isInteger(editingId);
  const editingPurchaseId = params.purchaseId ? Number(params.purchaseId) : null;
  const initialCardId = params.cardId ? Number(params.cardId) : null;
  const isEditingCardPurchase =
    !isEditingTransaction &&
    editingPurchaseId !== null &&
    Number.isInteger(editingPurchaseId) &&
    initialCardId !== null &&
    Number.isInteger(initialCardId);
  const isEditing = isEditingTransaction || isEditingCardPurchase;
  const initialCardMode =
    isEditingCardPurchase || (!isEditingTransaction && params.mode === 'card');

  const [type, setType] = useState<TransactionType>('EXPENSE');
  const [paymentMethod, setPaymentMethod] = useState<PaymentMethod>(
    initialCardMode ? 'CARD' : 'ACCOUNT'
  );
  const [amountCents, setAmountCents] = useState<number>(0);
  const [description, setDescription] = useState('');
  const [date, setDate] = useState(isoToBrDate(getTodayIsoDate()));

  const [accounts, setAccounts] = useState<AccountResponse[]>([]);
  const [accountId, setAccountId] = useState<number | null>(null);
  const [cards, setCards] = useState<CreditCardResponse[]>([]);
  const [creditCardId, setCreditCardId] = useState<number | null>(
    initialCardId !== null && Number.isInteger(initialCardId) ? initialCardId : null
  );
  const [installmentsText, setInstallmentsText] = useState('1');
  const [categoryId, setCategoryId] = useState<number | null>(null);

  const [isLoadingInitial, setIsLoadingInitial] = useState(true);
  const [fieldErrors, setFieldErrors] = useState<TransactionFormErrors>({});
  const [cardFieldError, setCardFieldError] = useState<string | null>(null);
  const [formError, setFormError] = useState<string | null>(null);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [limitWarningMessage, setLimitWarningMessage] = useState<string | null>(null);

  useEffect(() => {
    let active = true;

    async function loadInitialData() {
      setIsLoadingInitial(true);
      setFormError(null);
      try {
        const [activeAccounts, activeCards] = await Promise.all([
          accountsApi.list(false),
          creditCardsApi.list(isEditingCardPurchase),
        ]);
        if (!active) {
          return;
        }
        setAccounts(activeAccounts);
        setCards(activeCards);

        if (isEditingTransaction && editingId !== null) {
          const existing = await transactionsApi.findById(editingId);
          if (!active) {
            return;
          }
          setType(existing.type);
          setPaymentMethod('ACCOUNT');
          setAmountCents(existing.amountCents);
          setDescription(existing.description);
          setDate(isoToBrDate(existing.date));
          setAccountId(existing.accountId);
          setCategoryId(existing.categoryId);
        } else if (
          isEditingCardPurchase &&
          initialCardId !== null &&
          editingPurchaseId !== null
        ) {
          const existingPurchase = await creditCardsApi.getPurchase(
            initialCardId,
            editingPurchaseId
          );
          if (!active) {
            return;
          }
          setType('EXPENSE');
          setPaymentMethod('CARD');
          setAmountCents(existingPurchase.totalAmountCents);
          setDescription(existingPurchase.description);
          setDate(isoToBrDate(existingPurchase.purchaseDate));
          setCreditCardId(existingPurchase.creditCardId);
          setInstallmentsText(String(existingPurchase.installmentCount));
          setCategoryId(existingPurchase.categoryId);
        } else {
          if (activeAccounts.length > 0) {
            setAccountId(activeAccounts[0].id);
          }
          if (activeCards.length > 0) {
            setCreditCardId((prev) =>
              prev !== null && activeCards.some((c) => c.id === prev)
                ? prev
                : activeCards[0].id
            );
          }
        }
      } catch (err) {
        if (!active) {
          return;
        }
        setFormError(
          err instanceof ApiError
            ? err.message
            : 'Não foi possível carregar os dados iniciais.'
        );
      } finally {
        if (active) {
          setIsLoadingInitial(false);
        }
      }
    }

    void loadInitialData();

    return () => {
      active = false;
    };
  }, [
    editingId,
    editingPurchaseId,
    initialCardId,
    isEditingCardPurchase,
    isEditingTransaction,
  ]);

  function handleChangeType(nextType: TransactionType) {
    if (nextType === type) {
      return;
    }
    setType(nextType);
    if (nextType === 'INCOME') {
      setPaymentMethod('ACCOUNT');
    }
    setCategoryId(null);
    setFieldErrors((prev) => ({ ...prev, categoryId: undefined }));
  }

  function handleChangeAmount(text: string) {
    setAmountCents(extractDigitsToCents(text));
    if (fieldErrors.amountCents) {
      setFieldErrors((prev) => ({ ...prev, amountCents: undefined }));
    }
  }

  const parsedInstallments = Math.max(
    1,
    Math.min(99, Number.parseInt(installmentsText || '1', 10) || 1)
  );
  const firstInstallmentPreviewCents =
    amountCents > 0
      ? Math.floor(amountCents / parsedInstallments) +
        (amountCents % parsedInstallments)
      : 0;

  async function handleSubmit() {
    setFormError(null);
    setCardFieldError(null);

    const isCardMode =
      isEditingCardPurchase ||
      (!isEditingTransaction && type === 'EXPENSE' && paymentMethod === 'CARD');
    const isoDate = brDateToIso(date);

    const errors = validateTransactionForm({
      amountCents,
      description,
      date: isoDate ?? '',
      accountId: isCardMode ? 1 : accountId,
      categoryId,
    });
    if (errors.date) {
      errors.date = 'Informe uma data válida no formato dd-mm-aaaa.';
    }
    setFieldErrors(errors);

    if (isCardMode && creditCardId === null) {
      setCardFieldError('Selecione um cartão de crédito.');
      return;
    }

    if (Object.keys(errors).length > 0 || categoryId === null || !isoDate) {
      return;
    }

    setIsSubmitting(true);
    try {
      if (isCardMode && creditCardId !== null) {
        const purchasePayload = {
          categoryId,
          description: description.trim(),
          totalAmountCents: amountCents,
          installmentCount: parsedInstallments,
          purchaseDate: isoDate,
        };
        const saved =
          isEditingCardPurchase && editingPurchaseId !== null
            ? await creditCardsApi.updatePurchase(
                creditCardId,
                editingPurchaseId,
                purchasePayload
              )
            : await creditCardsApi.createPurchase(creditCardId, purchasePayload);

        if (saved.limitExceededWarning && saved.warningMessage) {
          setLimitWarningMessage(saved.warningMessage);
          return;
        }
        router.back();
        return;
      }

      if (accountId === null) {
        return;
      }

      const payload = {
        type,
        accountId,
        categoryId,
        description: description.trim(),
        amountCents,
        date: isoDate,
      };

      if (isEditingTransaction && editingId !== null) {
        await transactionsApi.update(editingId, payload);
      } else {
        await transactionsApi.create(payload);
      }

      router.back();
    } catch (err) {
      if (err instanceof ApiError) {
        setFormError(err.message);
      } else {
        setFormError('Não foi possível salvar a transação. Tente novamente.');
      }
    } finally {
      setIsSubmitting(false);
    }
  }

  const showCardMode =
    isEditingCardPurchase ||
    (!isEditingTransaction && type === 'EXPENSE' && paymentMethod === 'CARD');
  const selectedCardName =
    cards.find((card) => card.id === creditCardId)?.name ?? null;

  return (
    <SafeAreaView style={{ flex: 1, minHeight: 0 }} className="flex-1 min-h-0 bg-brand-black">
      <StatusBar style="light" />
      <KeyboardAvoidingView
        style={{ flex: 1, minHeight: 0 }}
        className="flex-1 min-h-0 bg-brand-black"
        behavior={Platform.OS === 'ios' ? 'padding' : undefined}
      >
        <View className="px-6 pt-6 pb-6 bg-brand-black">
          <View className="flex-row items-center justify-between mb-5">
            <Pressable
              onPress={() => router.back()}
              className="w-10 h-10 rounded-full bg-neutral-900 items-center justify-center"
            >
              <Ionicons name="arrow-back" size={20} color="#FFFFFF" />
            </Pressable>
            <Text className="font-poppins-semibold text-white text-lg">
              {isEditingCardPurchase
                ? 'Editar compra no cartão'
                : isEditingTransaction
                  ? 'Editar transação'
                  : 'Nova transação'}
            </Text>
            <View className="w-10" />
          </View>

          {!isEditingCardPurchase ? (
            <View className="flex-row bg-neutral-900 rounded-full p-1">
              <Pressable
                onPress={() => handleChangeType('EXPENSE')}
                className={
                  type === 'EXPENSE'
                    ? 'flex-1 bg-white rounded-full py-2.5 items-center'
                    : 'flex-1 rounded-full py-2.5 items-center'
                }
              >
                <Text
                  className={
                    type === 'EXPENSE'
                      ? 'font-poppins-semibold text-brand-black text-sm'
                      : 'font-poppins text-neutral-400 text-sm'
                  }
                >
                  Despesa
                </Text>
              </Pressable>

              <Pressable
                onPress={() => handleChangeType('INCOME')}
                className={
                  type === 'INCOME'
                    ? 'flex-1 bg-white rounded-full py-2.5 items-center'
                    : 'flex-1 rounded-full py-2.5 items-center'
                }
              >
                <Text
                  className={
                    type === 'INCOME'
                      ? 'font-poppins-semibold text-brand-black text-sm'
                      : 'font-poppins text-neutral-400 text-sm'
                  }
                >
                  Receita
                </Text>
              </Pressable>
            </View>
          ) : null}
        </View>

        <View
          style={{ flex: 1, minHeight: 0 }}
          className="flex-1 min-h-0 bg-brand-surface rounded-t-[32px] overflow-hidden"
        >
          {isLoadingInitial ? (
            <View className="flex-1 items-center justify-center">
              <ActivityIndicator size="large" color="#0A0A0A" />
            </View>
          ) : (
            <ScrollView
              style={{ flex: 1, minHeight: 0 }}
              contentContainerStyle={{ paddingHorizontal: 24, paddingTop: 28, paddingBottom: 48 }}
              keyboardShouldPersistTaps="handled"
            >
              <View className="w-full max-w-lg self-center gap-5">
                {formError ? (
                  <View className="rounded-2xl bg-neutral-200 border border-neutral-400 px-4 py-3">
                    <Text className="font-poppins-medium text-brand-black text-xs">
                      {formError}
                    </Text>
                  </View>
                ) : null}

                {!isEditing && type === 'EXPENSE' ? (
                  <View className="flex-row bg-white rounded-full p-1 border border-brand-border">
                    <Pressable
                      onPress={() => setPaymentMethod('ACCOUNT')}
                      className={
                        paymentMethod === 'ACCOUNT'
                          ? 'flex-1 bg-brand-black rounded-full py-2 items-center'
                          : 'flex-1 rounded-full py-2 items-center'
                      }
                    >
                      <Text
                        className={
                          paymentMethod === 'ACCOUNT'
                            ? 'font-poppins-semibold text-white text-xs'
                            : 'font-poppins text-brand-muted text-xs'
                        }
                      >
                        Conta / Carteira
                      </Text>
                    </Pressable>

                    <Pressable
                      onPress={() => setPaymentMethod('CARD')}
                      className={
                        paymentMethod === 'CARD'
                          ? 'flex-1 bg-brand-black rounded-full py-2 items-center'
                          : 'flex-1 rounded-full py-2 items-center'
                      }
                    >
                      <Text
                        className={
                          paymentMethod === 'CARD'
                            ? 'font-poppins-semibold text-white text-xs'
                            : 'font-poppins text-brand-muted text-xs'
                        }
                      >
                        Cartão de crédito
                      </Text>
                    </Pressable>
                  </View>
                ) : null}

                <View className="bg-brand-card rounded-2xl p-5 border border-brand-border">
                  <Text className="font-poppins-medium text-brand-muted text-xs mb-1">
                    {showCardMode ? 'Valor total da compra' : 'Valor'}
                  </Text>
                  <TextInput
                    value={formatCurrency(amountCents)}
                    onChangeText={handleChangeAmount}
                    keyboardType="number-pad"
                    editable={!isSubmitting}
                    className="font-poppins-bold text-brand-black text-3xl py-1"
                  />
                  {fieldErrors.amountCents ? (
                    <Text className="font-poppins text-neutral-700 text-xs mt-1">
                      {fieldErrors.amountCents}
                    </Text>
                  ) : null}
                </View>

                <View className="bg-brand-card rounded-2xl p-5 border border-brand-border gap-4">
                  <View>
                    <Text className="font-poppins-medium text-brand-black text-sm mb-2">
                      Descrição
                    </Text>
                    <TextInput
                      value={description}
                      onChangeText={setDescription}
                      placeholder="Ex.: Supermercado, Notebook..."
                      placeholderTextColor="#9CA3AF"
                      editable={!isSubmitting}
                      className="bg-brand-surface border border-brand-border rounded-2xl px-4 py-3 font-poppins text-brand-black text-sm"
                    />
                    {fieldErrors.description ? (
                      <Text className="font-poppins text-neutral-700 text-xs mt-1.5">
                        {fieldErrors.description}
                      </Text>
                    ) : null}
                  </View>

                  <View>
                    <Text className="font-poppins-medium text-brand-black text-sm mb-2">
                      {showCardMode ? 'Data da compra (dd-mm-aaaa)' : 'Data (dd-mm-aaaa)'}
                    </Text>
                    <TextInput
                      value={date}
                      onChangeText={(txt) => {
                        setDate(maskBrDateInput(txt));
                        if (fieldErrors.date) {
                          setFieldErrors((prev) => ({ ...prev, date: undefined }));
                        }
                      }}
                      keyboardType="number-pad"
                      placeholder="13-12-2026"
                      placeholderTextColor="#9CA3AF"
                      editable={!isSubmitting}
                      className="bg-brand-surface border border-brand-border rounded-2xl px-4 py-3 font-poppins text-brand-black text-base"
                    />
                    {fieldErrors.date ? (
                      <Text className="font-poppins text-neutral-700 text-xs mt-1.5">
                        {fieldErrors.date}
                      </Text>
                    ) : null}
                  </View>

                  {showCardMode ? (
                    <View>
                      <Text className="font-poppins-medium text-brand-black text-sm mb-2">
                        Número de parcelas (1 a 99)
                      </Text>
                      <TextInput
                        value={installmentsText}
                        onChangeText={(txt) =>
                          setInstallmentsText(txt.replace(/\D/g, '').slice(0, 2))
                        }
                        keyboardType="number-pad"
                        editable={!isSubmitting}
                        className="bg-brand-surface border border-brand-border rounded-2xl px-4 py-3 font-poppins text-brand-black text-sm"
                      />
                      {amountCents > 0 ? (
                        <Text className="font-poppins text-brand-muted text-xs mt-1.5">
                          {parsedInstallments}x — 1ª parcela de{' '}
                          {formatCurrency(firstInstallmentPreviewCents)}
                        </Text>
                      ) : null}
                    </View>
                  ) : null}
                </View>

                {showCardMode ? (
                  <View className="bg-brand-card rounded-2xl p-5 border border-brand-border">
                    <Text className="font-poppins-semibold text-brand-black text-base mb-3">
                      Cartão de crédito
                    </Text>
                    {isEditingCardPurchase ? (
                      <View className="flex-row flex-wrap gap-2">
                        <View className="rounded-full px-4 py-2 bg-brand-black border border-brand-black">
                          <Text className="font-poppins-medium text-white text-sm">
                            {selectedCardName ?? 'Cartão selecionado'}
                          </Text>
                        </View>
                      </View>
                    ) : cards.length === 0 ? (
                      <Text className="font-poppins text-brand-muted text-xs">
                        Cadastre um cartão na aba Cartões antes de lançar uma
                        compra parcelada.
                      </Text>
                    ) : (
                      <View className="flex-row flex-wrap gap-2">
                        {cards.map((card) => {
                          const selected = card.id === creditCardId;
                          return (
                            <Pressable
                              key={card.id}
                              onPress={() => {
                                setCreditCardId(card.id);
                                setCardFieldError(null);
                              }}
                              className={
                                selected
                                  ? 'rounded-full px-4 py-2 bg-brand-black border border-brand-black'
                                  : 'rounded-full px-4 py-2 bg-brand-surface border border-brand-border'
                              }
                            >
                              <Text
                                className={
                                  selected
                                    ? 'font-poppins-medium text-white text-sm'
                                    : 'font-poppins text-brand-black text-sm'
                                }
                              >
                                {card.name}
                              </Text>
                            </Pressable>
                          );
                        })}
                      </View>
                    )}
                    {cardFieldError ? (
                      <Text className="font-poppins text-neutral-700 text-xs mt-2">
                        {cardFieldError}
                      </Text>
                    ) : null}
                  </View>
                ) : (
                  <View className="bg-brand-card rounded-2xl p-5 border border-brand-border">
                    <Text className="font-poppins-semibold text-brand-black text-base mb-3">
                      Conta
                    </Text>
                    <View className="flex-row flex-wrap gap-2">
                      {accounts.map((account) => {
                        const selected = account.id === accountId;
                        return (
                          <Pressable
                            key={account.id}
                            onPress={() => {
                              setAccountId(account.id);
                              setFieldErrors((prev) => ({
                                ...prev,
                                accountId: undefined,
                              }));
                            }}
                            className={
                              selected
                                ? 'rounded-full px-4 py-2 bg-brand-black border border-brand-black'
                                : 'rounded-full px-4 py-2 bg-brand-surface border border-brand-border'
                            }
                          >
                            <Text
                              className={
                                selected
                                  ? 'font-poppins-medium text-white text-sm'
                                  : 'font-poppins text-brand-black text-sm'
                              }
                            >
                              {account.name}
                            </Text>
                          </Pressable>
                        );
                      })}
                    </View>
                    {fieldErrors.accountId ? (
                      <Text className="font-poppins text-neutral-700 text-xs mt-2">
                        {fieldErrors.accountId}
                      </Text>
                    ) : null}
                  </View>
                )}

                <View>
                  <CategorySelectorCard
                    type={type}
                    selectedCategoryId={categoryId}
                    onSelectCategory={(cat) => {
                      setCategoryId(cat ? cat.id : null);
                      setFieldErrors((prev) => ({
                        ...prev,
                        categoryId: undefined,
                      }));
                    }}
                  />
                  {fieldErrors.categoryId ? (
                    <Text className="font-poppins text-neutral-700 text-xs mt-2 px-1">
                      {fieldErrors.categoryId}
                    </Text>
                  ) : null}
                </View>

                <Pressable
                  onPress={() => void handleSubmit()}
                  disabled={isSubmitting}
                  className="bg-brand-black rounded-full py-4 items-center justify-center mt-2 active:opacity-80"
                >
                  {isSubmitting ? (
                    <ActivityIndicator color="#FFFFFF" />
                  ) : (
                    <Text className="font-poppins-semibold text-white text-base">
                      {isEditing
                        ? 'Salvar alterações'
                        : showCardMode
                          ? 'Lançar no cartão'
                          : 'Salvar transação'}
                    </Text>
                  )}
                </Pressable>
              </View>
            </ScrollView>
          )}
        </View>
      </KeyboardAvoidingView>

      {/* RN11: Aviso visual de limite ultrapassado (sem bloqueio) */}
      <Modal
        visible={limitWarningMessage !== null}
        transparent
        animationType="fade"
        onRequestClose={() => {
          setLimitWarningMessage(null);
          router.back();
        }}
      >
        <View className="flex-1 bg-black/50 justify-center px-6">
          <View className="bg-white rounded-3xl p-6 w-full max-w-md self-center">
            <Text className="font-poppins-semibold text-brand-black text-lg">
              {isEditingCardPurchase ? 'Compra atualizada' : 'Compra registrada'}
            </Text>
            <Text className="font-poppins text-brand-muted text-sm mt-2 mb-6 leading-5">
              {limitWarningMessage}
            </Text>
            <Pressable
              onPress={() => {
                setLimitWarningMessage(null);
                router.back();
              }}
              className="bg-brand-black rounded-full py-3.5 items-center"
            >
              <Text className="font-poppins-semibold text-white text-sm">
                Entendi
              </Text>
            </Pressable>
          </View>
        </View>
      </Modal>
    </SafeAreaView>
  );
}
