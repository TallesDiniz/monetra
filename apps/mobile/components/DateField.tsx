import { createElement, useEffect, useState } from 'react';
import { Platform, TextInput, View } from 'react-native';
import {
  brDateToIso,
  isoToBrDate,
  maskBrDateInput,
} from '@financas/shared';

interface DateFieldProps {
  /** ISO date string in YYYY-MM-DD format (or empty string). */
  value: string;
  /** Called with ISO date string (YYYY-MM-DD) or empty string when incomplete/invalid. */
  onChange: (isoDate: string) => void;
  disabled?: boolean;
  surface?: 'surface' | 'white';
  placeholder?: string;
}

/**
 * Cross-platform date input:
 * - On Web: native `<input type="date">` with browser calendar picker.
 * - On iOS/Android: numeric TextInput with automatic `dd-mm-aaaa` mask.
 */
export function DateField({
  value,
  onChange,
  disabled = false,
  surface = 'surface',
  placeholder = 'dd-mm-aaaa',
}: DateFieldProps) {
  const [brText, setBrText] = useState(() => (value ? isoToBrDate(value) : ''));

  useEffect(() => {
    if (value && /^\d{4}-\d{2}-\d{2}$/.test(value)) {
      const formatted = isoToBrDate(value);
      setBrText((prev) => (prev === formatted ? prev : formatted));
    } else if (!value) {
      setBrText('');
    }
  }, [value]);

  if (Platform.OS === 'web') {
    const bgColor = surface === 'white' ? '#FFFFFF' : '#F5F5F5';
    return (
      <View
        style={{
          backgroundColor: bgColor,
          borderColor: '#E5E5E5',
          borderWidth: 1,
          borderRadius: 16,
          overflow: 'hidden',
        }}
      >
        {createElement('input', {
          type: 'date',
          value: value ?? '',
          disabled,
          onChange: (event: { target: { value: string } }) => {
            onChange(event.target.value);
          },
          style: {
            width: '100%',
            boxSizing: 'border-box',
            border: 'none',
            outline: 'none',
            backgroundColor: 'transparent',
            color: '#0A0A0A',
            fontFamily: 'Poppins_400Regular, Poppins, sans-serif',
            fontSize: 15,
            padding: '12px 16px',
            minHeight: 48,
            cursor: disabled ? 'not-allowed' : 'pointer',
          },
        })}
      </View>
    );
  }

  return (
    <TextInput
      value={brText}
      onChangeText={(txt) => {
        const masked = maskBrDateInput(txt);
        setBrText(masked);
        const iso = brDateToIso(masked);
        onChange(iso ?? '');
      }}
      keyboardType="number-pad"
      placeholder={placeholder}
      placeholderTextColor="#9CA3AF"
      editable={!disabled}
      className={
        surface === 'white'
          ? 'bg-white border border-brand-border rounded-2xl px-4 py-3.5 font-poppins text-brand-black text-base'
          : 'bg-brand-surface border border-brand-border rounded-2xl px-4 py-3 font-poppins text-brand-black text-base'
      }
    />
  );
}
