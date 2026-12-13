import React from 'react';

interface BrandLogoProps {
  variant?: 'dark' | 'light';
  size?: 'sm' | 'md' | 'lg';
}

export const BrandLogo: React.FC<BrandLogoProps> = ({
  variant = 'light',
  size = 'md',
}) => {
  const iconSize = size === 'lg' ? 46 : size === 'sm' ? 32 : 40;
  const strokeColor = variant === 'light' ? '#FFFFFF' : '#064E3B';

  return (
    <div className="inline-flex items-center gap-3 select-none">
      <div className="relative shrink-0" style={{ width: iconSize, height: iconSize }}>
        <svg
          viewBox="0 0 48 48"
          fill="none"
          xmlns="http://www.w3.org/2000/svg"
          className="w-full h-full"
          aria-hidden="true"
        >
          {/* Serving Cloche Dome */}
          <path
            d="M24 10C25.6569 10 27 8.65685 27 7C27 5.34315 25.6569 4 24 4C22.3431 4 21 5.34315 21 7C21 8.65685 22.3431 10 24 10Z"
            stroke={strokeColor}
            strokeWidth="2.4"
          />
          <path
            d="M8 30C8 21.1634 15.1634 14 24 14C32.8366 14 40 21.1634 40 30H8Z"
            stroke={strokeColor}
            strokeWidth="2.4"
            strokeLinejoin="round"
          />
          <path
            d="M5 34H43"
            stroke={strokeColor}
            strokeWidth="2.6"
            strokeLinecap="round"
          />
          {/* Emerald Check Circle */}
          <circle cx="35" cy="31" r="9" fill="#10B981" stroke="#064E3B" strokeWidth="2" />
          <path
            d="M31.2 31.2L33.8 33.8L39.2 28.4"
            stroke="#FFFFFF"
            strokeWidth="2.4"
            strokeLinecap="round"
            strokeLinejoin="round"
          />
        </svg>
      </div>
      <div className="leading-tight">
        <span
          className={`font-display font-bold tracking-tight block ${
            size === 'lg' ? 'text-2xl' : size === 'sm' ? 'text-lg' : 'text-xl'
          } ${variant === 'light' ? 'text-white' : 'text-[#064E3B]'}`}
        >
          KantinCheck
        </span>
      </div>
    </div>
  );
};
