/* Library Management System - Person 1 UI/UX JavaScript */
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
                dueDate.textContent = '—';
                return;
            }
            var parts = loanDate.value.split('-');
            var date = new Date(Date.UTC(Number(parts[0]), Number(parts[1]) - 1, Number(parts[2])));
            if (isNaN(date.getTime())) {
                dueDate.textContent = '—';
                return;
            }
            date.setUTCDate(date.getUTCDate() + loanDays);
            dueDate.textContent = date.toISOString().slice(0, 10);
        }

        loanDate.addEventListener('change', update);
        loanDate.addEventListener('input', update);
        update();
    }

    // Limit date pickers marked with data-max-today to the current local date.
    function initDateLimits() {
        var today = new Date();
        var month = String(today.getMonth() + 1).padStart(2, '0');
        var day = String(today.getDate()).padStart(2, '0');
        var isoToday = today.getFullYear() + '-' + month + '-' + day;
        document.querySelectorAll('input[type="date"][data-max-today]').forEach(function (input) {
            input.max = isoToday;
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

    // Auto-dismiss flash messages after 5 seconds.
    function initAutoDismiss() {
        setTimeout(function () {
            document.querySelectorAll('.flash').forEach(function (flash) {
                flash.style.transition = 'opacity 0.4s';
                flash.style.opacity = '0';
                setTimeout(function () { flash.remove(); }, 400);
            });
        }, 5000);
    }

    // Table row selection highlight (accessible).
    function initTableRows() {
        document.querySelectorAll('table tbody tr').forEach(function (row) {
            row.addEventListener('keydown', function (e) {
                if (e.key === 'Enter' || e.key === ' ') {
                    var link = row.querySelector('a');
                    if (link) link.click();
                }
            });
            row.setAttribute('tabindex', '0');
            row.setAttribute('role', 'row');
        });
    }

    document.addEventListener('DOMContentLoaded', function () {
        initFormGuard();
        initBorrowDueDate();
        initDateLimits();
        initConfirmLinks();
        initAutoDismiss();
        initTableRows();
    });
})();
