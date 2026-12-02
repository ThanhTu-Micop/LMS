/* Library Management System - UI JavaScript */
/* No framework; vanilla JS only. */

(function () {
    'use strict';

    // Disable submit buttons after click to avoid double submission.
    function initFormGuard() {
        document.querySelectorAll('form[data-guard]').forEach(function (form) {
            form.addEventListener('submit', function () {
                var btns = form.querySelectorAll('button[type="submit"]');
                btns.forEach(function (btn) {
                    btn.disabled = true;
                });
            });
        });
    }

    // Browsers can restore a page with submit buttons still disabled.
    function initSubmitReenable() {
        window.addEventListener('pageshow', function () {
            document.querySelectorAll('form[data-guard] button[type="submit"]').forEach(function (btn) {
                btn.disabled = false;
            });
        });
    }

    // Trim text fields on blur; server-side validation remains authoritative.
    function initTrimInputs() {
        document.querySelectorAll('input[type="text"], input[type="email"], textarea').forEach(function (field) {
            field.addEventListener('blur', function () {
                var trimmed = field.value.trim();
                if (field.value !== trimmed) {
                    field.value = trimmed;
                }
            });
        });
    }

    // Reflect native constraint validation in aria-invalid for assistive technology.
    function initClientValidation() {
        document.querySelectorAll('form[data-guard]').forEach(function (form) {
            form.addEventListener('invalid', function (event) {
                event.target.setAttribute('aria-invalid', 'true');
            }, true);
            form.addEventListener('input', function (event) {
                var field = event.target;
                if (field.willValidate && field.validity.valid) {
                    field.removeAttribute('aria-invalid');
                }
            });
        });
    }

    // Cross-field validation for the loan-history date range.
    function initDateRangeValidation() {
        var fromDate = document.getElementById('historyFrom');
        var toDate = document.getElementById('historyTo');
        if (!fromDate || !toDate) {
            return;
        }

        function validateRange() {
            toDate.setCustomValidity('');
            if (fromDate.value && toDate.value && fromDate.value > toDate.value) {
                toDate.setCustomValidity('To date must be on or after the from date.');
            }
        }

        fromDate.addEventListener('change', validateRange);
        toDate.addEventListener('change', validateRange);
        validateRange();
    }

    // Move focus to the first server-side error for keyboard and screen-reader users.
    function initErrorFocus() {
        var firstError = document.querySelector('.flash-error, [aria-invalid="true"]');
        if (!firstError) {
            return;
        }
        if (!firstError.hasAttribute('tabindex')) {
            firstError.setAttribute('tabindex', '-1');
        }
        firstError.focus();
    }

    function pad2(value) {
        return value < 10 ? '0' + value : String(value);
    }

    // Keep the computed due date in sync while the user edits the loan date.
    function initBorrowDueDate() {
        var loanDate = document.getElementById('loanDate');
        var dueDate = document.getElementById('dueDateDisplay');
        if (!loanDate || !dueDate) {
            return;
        }

        var loanDays = parseInt(dueDate.getAttribute('data-loan-days'), 10);
        if (isNaN(loanDays)) {
            loanDays = 14;
        }

        function update() {
            if (!loanDate.value) {
                dueDate.textContent = '\u2014';
                return;
            }
            var parts = loanDate.value.split('-');
            var date = new Date(Date.UTC(Number(parts[0]), Number(parts[1]) - 1, Number(parts[2])));
            if (isNaN(date.getTime())) {
                dueDate.textContent = '\u2014';
                return;
            }
            date.setUTCDate(date.getUTCDate() + loanDays);
            dueDate.textContent = pad2(date.getUTCDate()) + '/' + pad2(date.getUTCMonth() + 1) + '/' + date.getUTCFullYear();
        }

        loanDate.addEventListener('change', update);
        loanDate.addEventListener('input', update);
        update();
    }

    // Present ISO dates from server flash messages as dd/MM/yyyy.
    function initFlashDates() {
        var isoDate = /\b(\d{4})-(\d{2})-(\d{2})\b/g;
        var walker;
        var nodes;
        var i;

        document.querySelectorAll('.flash').forEach(function (flash) {
            walker = document.createTreeWalker(flash, NodeFilter.SHOW_TEXT);
            nodes = [];
            while (walker.nextNode()) {
                nodes.push(walker.currentNode);
            }
            for (i = 0; i < nodes.length; i += 1) {
                nodes[i].nodeValue = nodes[i].nodeValue.replace(isoDate, function (match, year, month, day) {
                    return day + '/' + month + '/' + year;
                });
            }
        });
    }

    // Confirm before destructive action.
    function initConfirmLinks() {
        document.querySelectorAll('[data-confirm]').forEach(function (el) {
            el.addEventListener('click', function (e) {
                var msg = el.getAttribute('data-confirm') || 'Are you sure you want to perform this action?';
                if (!confirm(msg)) {
                    e.preventDefault();
                    return false;
                }
            });
        });
    }

    // Collapse the primary navigation behind a hamburger button on mobile.
    function initNavToggle() {
        var toggle = document.querySelector('.nav-toggle');
        var nav = document.getElementById('app-nav');
        if (!toggle || !nav) {
            return;
        }

        function setOpen(open) {
            nav.classList.toggle('open', open);
            toggle.setAttribute('aria-expanded', open ? 'true' : 'false');
        }

        toggle.addEventListener('click', function (event) {
            event.stopPropagation();
            setOpen(!nav.classList.contains('open'));
        });

        nav.querySelectorAll('a').forEach(function (link) {
            link.addEventListener('click', function () {
                setOpen(false);
            });
        });

        document.addEventListener('click', function (event) {
            if (!nav.classList.contains('open')) {
                return;
            }
            if (nav.contains(event.target) || toggle.contains(event.target)) {
                return;
            }
            setOpen(false);
        });

        document.addEventListener('keydown', function (event) {
            if (event.key === 'Escape') {
                setOpen(false);
            }
        });

        window.addEventListener('resize', function () {
            if (window.innerWidth > 768) {
                setOpen(false);
            }
        });
    }

    document.addEventListener('DOMContentLoaded', function () {
        initFormGuard();
        initSubmitReenable();
        initTrimInputs();
        initClientValidation();
        initBorrowDueDate();
        initDateRangeValidation();
        initFlashDates();
        initConfirmLinks();
        initErrorFocus();
        initNavToggle();
    });
})();
