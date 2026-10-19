import { useEffect, useRef } from "react";

import { PERIOD_PRESETS } from "../../utils/period";
import type { PeriodPreset } from "../../utils/period";

interface PeriodPickerProps {
    preset: PeriodPreset;
    customFrom: string;
    customTo: string;
    today: string;
    onPresetChange: (preset: PeriodPreset) => void;
    onCustomChange: (from: string, to: string) => void;
}

export default function PeriodPicker({
    preset,
    customFrom,
    customTo,
    today,
    onPresetChange,
    onCustomChange,
}: PeriodPickerProps) {

    const groupRef =
        useRef<HTMLDivElement>(null);

    useEffect(() => {
        const group = groupRef.current;
        const active = group?.querySelector<HTMLElement>('[aria-pressed="true"]');

        if (group && active && group.scrollWidth > group.clientWidth) {
            group.scrollTo({ left: active.offsetLeft - 4, behavior: "smooth" });
        }
    }, [preset]);

    return (
        <div className="flex min-w-0 flex-col gap-3 lg:items-end">

            <div
                ref={groupRef}
                role="group"
                aria-label="Period"
                className="relative flex gap-1 overflow-x-auto rounded-xl bg-gray-100 p-1 lg:flex-wrap"
            >
                {PERIOD_PRESETS.map((option) => {
                    const isActive =
                        option.value === preset;

                    return (
                        <button
                            key={option.value}
                            type="button"
                            aria-pressed={isActive}
                            onClick={() => onPresetChange(option.value)}
                            className={`rounded-lg px-3 py-1.5 text-sm font-medium whitespace-nowrap transition-colors focus-visible:outline-2 focus-visible:outline-indigo-500 ${
                                isActive
                                    ? "bg-white text-indigo-700 shadow-sm"
                                    : "text-gray-600 hover:text-gray-900"
                            }`}
                        >
                            {option.label}
                        </button>
                    );
                })}
            </div>

            {preset === "custom" && (
                <div className="flex flex-wrap items-center gap-2 text-sm">
                    <label className="flex items-center gap-2 text-gray-600">
                        From
                        <input
                            type="date"
                            value={customFrom}
                            max={customTo || today}
                            onChange={(event) => onCustomChange(event.target.value, customTo)}
                            className="rounded-lg border border-gray-300 px-2 py-1 text-gray-900 focus:border-indigo-500 focus:outline-none"
                        />
                    </label>

                    <label className="flex items-center gap-2 text-gray-600">
                        To
                        <input
                            type="date"
                            value={customTo}
                            min={customFrom || undefined}
                            max={today}
                            onChange={(event) => onCustomChange(customFrom, event.target.value)}
                            className="rounded-lg border border-gray-300 px-2 py-1 text-gray-900 focus:border-indigo-500 focus:outline-none"
                        />
                    </label>
                </div>
            )}

        </div>
    );
}
