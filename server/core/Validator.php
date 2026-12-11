<?php

declare(strict_types=1);

namespace Swivly\Core;

final class Validator
{
    private array $errors = [];

    public function required(array $data, string $field, string $label): self
    {
        $value = $data[$field] ?? null;
        if ($value === null || (is_string($value) && trim($value) === '')) {
            $this->errors[$field] = "$label wajib diisi.";
        }
        return $this;
    }

    public function email(array $data, string $field): self
    {
        $value = trim((string)($data[$field] ?? ''));
        if ($value !== '' && !filter_var($value, FILTER_VALIDATE_EMAIL)) {
            $this->errors[$field] = 'Format email tidak valid.';
        }
        return $this;
    }

    public function username(array $data, string $field): self
    {
        $value = trim((string)($data[$field] ?? ''));
        if ($value !== '' && !preg_match('/^[a-zA-Z0-9_]{3,24}$/', $value)) {
            $this->errors[$field] = 'Username harus 3-24 karakter (huruf, angka, atau underscore).';
        }
        return $this;
    }

    public function minLength(array $data, string $field, int $min, string $label): self
    {
        $value = (string)($data[$field] ?? '');
        if ($value !== '' && mb_strlen($value) < $min) {
            $this->errors[$field] = "$label minimal $min karakter.";
        }
        return $this;
    }

    public function maxLength(array $data, string $field, int $max, string $label): self
    {
        $value = (string)($data[$field] ?? '');
        if (mb_strlen($value) > $max) {
            $this->errors[$field] = "$label maksimal $max karakter.";
        }
        return $this;
    }

    public function inEnum(array $data, string $field, array $allowed, string $label): self
    {
        if (isset($data[$field]) && $data[$field] !== '') {
            if (!in_array((string)$data[$field], $allowed, true)) {
                $this->errors[$field] = "$label tidak valid.";
            }
        }
        return $this;
    }

    public function positiveNumber(array $data, string $field, string $label): self
    {
        if (isset($data[$field])) {
            if (!is_numeric($data[$field]) || (float)$data[$field] <= 0) {
                $this->errors[$field] = "$label harus lebih besar dari 0.";
            }
        }
        return $this;
    }

    public function nonNegativeNumber(array $data, string $field, string $label): self
    {
        if (isset($data[$field])) {
            if (!is_numeric($data[$field]) || (float)$data[$field] < 0) {
                $this->errors[$field] = "$label tidak boleh negatif.";
            }
        }
        return $this;
    }

    public function date(array $data, string $field, string $label): self
    {
        $value = trim((string)($data[$field] ?? ''));
        if ($value !== '' && !preg_match('/^\d{4}-\d{2}-\d{2}$/', $value)) {
            $this->errors[$field] = "$label harus berformat YYYY-MM-DD.";
        }
        return $this;
    }

    public function fails(): bool
    {
        return !empty($this->errors);
    }

    public function errors(): array
    {
        return $this->errors;
    }
}
